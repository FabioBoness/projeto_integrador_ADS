package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.*;
import com.unoesc.analisecredito.domain.enums.ClassificacaoRisco;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Port fiel do {@code MotorDecisaoCredito} do sistema original:
 * <ul>
 *     <li>Lê parâmetros, pesos personalizados, faixas de decisão e regras de alçada da linha</li>
 *     <li>Executa simulação financeira (Price, SAC Pré/Pós, SPV) com carência e indexador</li>
 *     <li>Verifica alertas de enquadramento nos limites da linha</li>
 *     <li>Calcula capacidade líquida, liquidez, solvência, endividamento projetado e perda esperada (EL)</li>
 *     <li>Determina alçada exigida (Níveis 1 a 4), pontos fortes, pontos de atenção e parecer técnico</li>
 * </ul>
 */
@Service
public class AnaliseMotorCompletoService {

    private static final BigDecimal CEM = new BigDecimal("100");

    public record FatorAvaliado(String fator, String resultado, double peso, String situacao, boolean ativo) {}

    public record AnaliseCompletaResult(
        Analise analise,
        CalculadoraFinanceiraService.SimulacaoDetalhada simulacao,
        BigDecimal pontuacaoFinal,
        String classificacaoRisco,
        String recomendacao,
        int niveisExigidos,
        BigDecimal capacidadePagamento,
        BigDecimal endividamentoProjetado,
        BigDecimal coberturaGarantias,
        BigDecimal liquidez,
        BigDecimal solvencia,
        BigDecimal perdaEsperada,
        List<String> alertasEnquadramento,
        List<FatorAvaliado> fatoresAvaliados
    ) {}

    private final CalculadoraFinanceiraService calculadoraService;
    private final ParametroCreditoRepository parametroRepository;
    private final PesoIndicadorRepository pesoRepository;
    private final FaixaDecisaoRepository faixaRepository;
    private final RegraAlcadaRepository regraAlcadaRepository;
    private final GarantiaRepository garantiaRepository;
    private final AnaliseRepository analiseRepository;
    private final PropostaCreditoRepository propostaRepository;
    private final VotoAnaliseRepository votoRepository;
    private final FormatUtils fmt;

    public AnaliseMotorCompletoService(
            CalculadoraFinanceiraService calculadoraService,
            ParametroCreditoRepository parametroRepository,
            PesoIndicadorRepository pesoRepository,
            FaixaDecisaoRepository faixaRepository,
            RegraAlcadaRepository regraAlcadaRepository,
            GarantiaRepository garantiaRepository,
            AnaliseRepository analiseRepository,
            PropostaCreditoRepository propostaRepository,
            VotoAnaliseRepository votoRepository,
            FormatUtils fmt) {
        this.calculadoraService = calculadoraService;
        this.parametroRepository = parametroRepository;
        this.pesoRepository = pesoRepository;
        this.faixaRepository = faixaRepository;
        this.regraAlcadaRepository = regraAlcadaRepository;
        this.garantiaRepository = garantiaRepository;
        this.analiseRepository = analiseRepository;
        this.propostaRepository = propostaRepository;
        this.votoRepository = votoRepository;
        this.fmt = fmt;
    }

    @Transactional
    public AnaliseCompletaResult executarAnaliseCompleta(PropostaCredito proposta) {
        Cliente cliente = proposta.getCliente();
        OperacaoCredito operacao = proposta.getOperacao();
        LinhaCredito linha = operacao != null ? operacao.getLinhaCredito() : proposta.getLinhaCredito();

        ParametroCredito param = linha != null
            ? parametroRepository.findFirstByLinhaCreditoIdAndAtivoTrue(linha.getId()).orElse(null)
            : null;

        BigDecimal taxaMinima = param != null ? param.getTaxaJurosMinima() : new BigDecimal("1.5");
        BigDecimal taxaEfetiva = operacao != null ? operacao.getTaxaJuros() : (proposta.getTaxaJurosMensal() != null ? proposta.getTaxaJurosMensal() : taxaMinima);
        int prazo = operacao != null ? operacao.getPrazoMeses() : (proposta.getPrazoMeses() != null ? proposta.getPrazoMeses() : 24);
        SistemaAmortizacao sistema = operacao != null ? operacao.getSistemaAmortizacao() : proposta.getSistemaAmortizacao();
        int carencia = operacao != null ? operacao.getCarenciaMeses() : 0;
        BigDecimal valor = operacao != null ? operacao.getValorFinanciado() : proposta.getValorSolicitado();

        TaxaMercado indexadorObj = null;
        if (operacao != null && operacao.getIndexador() != null) {
            indexadorObj = operacao.getIndexador();
        } else if (param != null && param.getIndexador() != null && sistema.exigeIndexador()) {
            indexadorObj = param.getIndexador();
        }

        CalculadoraFinanceiraService.SimulacaoDetalhada simulacao = calculadoraService.simularCompleto(
            valor,
            taxaEfetiva,
            prazo,
            sistema,
            carencia,
            indexadorObj != null ? indexadorObj.getValorAtual() : null,
            indexadorObj != null ? indexadorObj.getPeriodicidade() : "a.a.",
            indexadorObj != null ? indexadorObj.getNome() : null
        );

        // Alertas de enquadramento
        List<String> alertas = new ArrayList<>();
        if (param != null) {
            if (valor.compareTo(param.getValorMinimoOperacao()) < 0) {
                alertas.add("Valor solicitado (R$ " + fmt.moeda(valor) + ") abaixo do mínimo da linha (R$ " + fmt.moeda(param.getValorMinimoOperacao()) + ").");
            }
            if (valor.compareTo(param.getValorMaximoOperacao()) > 0) {
                alertas.add("Valor solicitado (R$ " + fmt.moeda(valor) + ") acima do máximo da linha (R$ " + fmt.moeda(param.getValorMaximoOperacao()) + ").");
            }
            if (prazo < param.getPrazoMinimoMeses() || prazo > param.getPrazoMaximoMeses()) {
                alertas.add("Prazo (" + prazo + " meses) fora dos limites da linha (" + param.getPrazoMinimoMeses() + " a " + param.getPrazoMaximoMeses() + " meses).");
            }
            if (carencia < param.getCarenciaMinimaMeses() || carencia > param.getCarenciaMaximaMeses()) {
                alertas.add("Carência (" + carencia + " meses) fora dos limites da linha (" + param.getCarenciaMinimaMeses() + " a " + param.getCarenciaMaximaMeses() + " meses).");
            }
            if (taxaEfetiva.compareTo(param.getTaxaJurosMinima()) < 0) {
                alertas.add("Taxa contratada (" + fmt.num(taxaEfetiva, 2) + "% a.m.) abaixo da taxa mínima da linha (" + fmt.num(param.getTaxaJurosMinima(), 2) + "% a.m.).");
            }
            if (param.getTaxaJurosMaxima() != null && taxaEfetiva.compareTo(param.getTaxaJurosMaxima()) > 0) {
                alertas.add("Taxa contratada (" + fmt.num(taxaEfetiva, 2) + "% a.m.) acima da taxa máxima da linha (" + fmt.num(param.getTaxaJurosMaxima(), 2) + "% a.m.).");
            }
            List<String> aceitos = param.getSistemasList();
            if (!aceitos.isEmpty() && !aceitos.contains(sistema.name()) && sistema != SistemaAmortizacao.SAC) {
                alertas.add("Sistema de amortização (" + sistema.getDescricao() + ") não está habilitado nos parâmetros da linha.");
            }
            if (sistema.exigeIndexador() && indexadorObj == null) {
                alertas.add("Sistema " + sistema.getDescricao() + " exige Indexador de Referência cadastrado na linha.");
            }
        }

        BigDecimal prestacaoInicial = simulacao.dto().prestacaoInicial();
        BigDecimal renda = safe(cliente.getRendaMensal());
        BigDecimal despesa = safe(cliente.getDespesaMensal());
        BigDecimal endivAtual = safe(cliente.getEndividamentoAtual());
        BigDecimal patrimonio = safe(cliente.getPatrimonioTotal());
        BigDecimal movimentacao = safe(cliente.getMovimentacaoMediaMensal());
        if (movimentacao.compareTo(BigDecimal.ZERO) <= 0) {
            movimentacao = renda;
        }

        BigDecimal capacidadePagamento = renda.subtract(despesa).subtract(endivAtual).max(BigDecimal.ZERO);
        BigDecimal endividamentoProjetado = renda.compareTo(BigDecimal.ZERO) > 0
            ? endivAtual.add(prestacaoInicial).divide(renda, 6, RoundingMode.HALF_UP).multiply(CEM)
            : new BigDecimal("100.00");

        BigDecimal obrigacoesTotais = endivAtual.add(valor).max(new BigDecimal("1000.00"));
        BigDecimal liquidez = movimentacao.multiply(new BigDecimal("12")).divide(obrigacoesTotais, 4, RoundingMode.HALF_UP);
        BigDecimal solvencia = patrimonio.divide(obrigacoesTotais, 4, RoundingMode.HALF_UP);

        // Garantias
        BigDecimal somaGarantias = BigDecimal.ZERO;
        BigDecimal somaGarantiasReais = BigDecimal.ZERO;
        List<String> tiposGarantiaOp = new ArrayList<>();
        if (operacao != null) {
            for (Garantia g : garantiaRepository.findByOperacaoId(operacao.getId())) {
                somaGarantias = somaGarantias.add(safe(g.getValorGarantia()));
                if (g.getTipoGarantia() != null && !g.getTipoGarantia().isBlank()) {
                    tiposGarantiaOp.add(g.getTipoGarantia());
                }
                if (RegraAlcada.ehGarantiaReal(g.getTipoGarantia())) {
                    somaGarantiasReais = somaGarantiasReais.add(safe(g.getValorGarantia()));
                }
            }
        } else if (proposta.getValorGarantia() != null && proposta.getValorGarantia().compareTo(BigDecimal.ZERO) > 0) {
            somaGarantias = proposta.getValorGarantia();
            if (proposta.getTipoGarantia() != null && !proposta.getTipoGarantia().isBlank()) {
                tiposGarantiaOp.add(proposta.getTipoGarantia());
            }
            if (RegraAlcada.ehGarantiaReal(proposta.getTipoGarantia())) {
                somaGarantiasReais = proposta.getValorGarantia();
            }
        }

        BigDecimal valorBase = valor.max(BigDecimal.ONE);
        BigDecimal coberturaGarantias = somaGarantias.divide(valorBase, 6, RoundingMode.HALF_UP).multiply(CEM);
        BigDecimal coberturaGarantiaReal = somaGarantiasReais.divide(valorBase, 6, RoundingMode.HALF_UP).multiply(CEM);

        int score = cliente.getScore() != null ? cliente.getScore() : 500;
        BigDecimal pd = score >= 800 ? new BigDecimal("0.015")
            : score >= 650 ? new BigDecimal("0.035")
            : score >= 500 ? new BigDecimal("0.075")
            : new BigDecimal("0.180");
        BigDecimal lgd = BigDecimal.ONE.subtract(coberturaGarantias.divide(CEM, 6, RoundingMode.HALF_UP).multiply(new BigDecimal("0.70")))
            .max(new BigDecimal("0.20"));
        BigDecimal perdaEsperada = FormatUtils.round2(valor.multiply(pd).multiply(lgd));

        // Pontuações base (0 a 100)
        double ptsScore = Math.min(100.0, Math.max(0.0, score / 10.0));
        String sitScore = score >= 600 ? "Adequado" : "Atenção";

        double ptsCapacidade;
        String sitCapacidade;
        if (capacidadePagamento.compareTo(prestacaoInicial.multiply(new BigDecimal("2.0"))) >= 0) {
            ptsCapacidade = 100.0; sitCapacidade = "Excelente";
        } else if (capacidadePagamento.compareTo(prestacaoInicial) >= 0) {
            ptsCapacidade = 80.0; sitCapacidade = "Adequada";
        } else if (capacidadePagamento.compareTo(prestacaoInicial.multiply(new BigDecimal("0.7"))) >= 0) {
            ptsCapacidade = 50.0; sitCapacidade = "Atenção";
        } else {
            ptsCapacidade = 20.0; sitCapacidade = "Crítica";
        }

        double ptsEndiv;
        String sitEndiv;
        if (endividamentoProjetado.compareTo(new BigDecimal("25.0")) <= 0) {
            ptsEndiv = 100.0; sitEndiv = "Baixo";
        } else if (endividamentoProjetado.compareTo(new BigDecimal("35.0")) <= 0) {
            ptsEndiv = 80.0; sitEndiv = "Moderado";
        } else if (endividamentoProjetado.compareTo(new BigDecimal("50.0")) <= 0) {
            ptsEndiv = 50.0; sitEndiv = "Elevado";
        } else {
            ptsEndiv = 15.0; sitEndiv = "Crítico";
        }

        double ptsGarantia;
        String sitGarantia;
        if (coberturaGarantias.compareTo(new BigDecimal("130.0")) >= 0) {
            ptsGarantia = 100.0; sitGarantia = "Excelente";
        } else if (coberturaGarantias.compareTo(new BigDecimal("100.0")) >= 0) {
            ptsGarantia = 85.0; sitGarantia = "Adequada";
        } else if (coberturaGarantias.compareTo(new BigDecimal("50.0")) >= 0) {
            ptsGarantia = 55.0; sitGarantia = "Parcial";
        } else {
            ptsGarantia = 20.0; sitGarantia = "Insuficiente";
        }

        int tempoMeses = cliente.getTempoAtividadeMeses() != null ? cliente.getTempoAtividadeMeses() : 12;
        double ptsTempo;
        String sitTempo;
        if (tempoMeses >= 48) {
            ptsTempo = 100.0; sitTempo = "Excelente";
        } else if (tempoMeses >= 24) {
            ptsTempo = 80.0; sitTempo = "Adequado";
        } else {
            ptsTempo = 50.0; sitTempo = "Inicial";
        }

        // Pesos configurados na linha
        Map<String, PesoIndicador> pesosDb = new HashMap<>();
        if (param != null) {
            for (PesoIndicador p : pesoRepository.findByParametroId(param.getId())) {
                pesosDb.put(p.getIndicador().toLowerCase(Locale.ROOT), p);
            }
        }

        double[] wScore = resolveWeight(pesosDb, "score", 0.25);
        double[] wCap = resolveWeight(pesosDb, "capacidade_pagamento", 0.25);
        double[] wEndiv = resolveWeight(pesosDb, "endividamento", 0.20);
        double[] wGar = resolveWeight(pesosDb, "garantias", 0.15);
        double[] wTempo = resolveWeight(pesosDb, "tempo_relacionamento", 0.15);

        double pontuacao = (ptsScore * wScore[0])
            + (ptsCapacidade * wCap[0])
            + (ptsEndiv * wEndiv[0])
            + (ptsGarantia * wGar[0])
            + (ptsTempo * wTempo[0]);

        boolean restricaoCritica = Boolean.TRUE.equals(cliente.getInadimplenciaInterna())
            || Boolean.TRUE.equals(cliente.getInadimplenciaMercado());
        if (restricaoCritica) {
            pontuacao = Math.max(0.0, pontuacao - 35.0);
        }
        BigDecimal pontuacaoFinal = BigDecimal.valueOf(pontuacao).setScale(2, RoundingMode.HALF_UP);

        // Faixas de decisão
        String classificacao = null;
        String recomendacao = null;
        if (param != null) {
            for (FaixaDecisao f : faixaRepository.findByParametroIdOrderByPontuacaoMinimaDesc(param.getId())) {
                if (pontuacaoFinal.compareTo(f.getPontuacaoMinima()) >= 0
                        && pontuacaoFinal.compareTo(f.getPontuacaoMaxima()) <= 0) {
                    classificacao = f.getClassificacao();
                    recomendacao = f.getResultadoSugerido();
                    break;
                }
            }
        }
        if (classificacao == null) {
            if (pontuacaoFinal.compareTo(new BigDecimal("80")) >= 0) {
                classificacao = "A - Risco Baixo"; recomendacao = "APROVADO";
            } else if (pontuacaoFinal.compareTo(new BigDecimal("65")) >= 0) {
                classificacao = "B - Risco Moderado"; recomendacao = "APROVADO";
            } else if (pontuacaoFinal.compareTo(new BigDecimal("45")) >= 0) {
                classificacao = "C - Risco Alto"; recomendacao = "APROVADO_COM_RESSALVA";
            } else {
                classificacao = "D - Risco Crítico"; recomendacao = "REPROVADO";
            }
        }
        if (restricaoCritica && "APROVADO".equals(recomendacao)) {
            recomendacao = Boolean.TRUE.equals(cliente.getInadimplenciaInterna()) ? "REPROVADO" : "APROVADO_COM_RESSALVA";
        }

        // Regras de alçada
        int niveisExigidos = 1;
        List<RegraAlcada> regrasAlcada = linha != null
            ? regraAlcadaRepository.findByLinhaCreditoIdAndAtivoTrueOrderByNiveisExigidosAscValorMinimoAsc(linha.getId())
            : List.of();
        for (RegraAlcada r : regrasAlcada) {
            if (r.atendeCondicoes(valor, endividamentoProjetado, classificacao, coberturaGarantiaReal, tiposGarantiaOp)) {
                niveisExigidos = Math.max(niveisExigidos, r.getNiveisExigidos());
            }
        }
        if (regrasAlcada.isEmpty()) {
            if (valor.compareTo(new BigDecimal("1000000.00")) > 0 || classificacao.startsWith("D")) niveisExigidos = 4;
            else if (valor.compareTo(new BigDecimal("200000.00")) > 0 || classificacao.startsWith("C")) niveisExigidos = 3;
            else if (valor.compareTo(new BigDecimal("50000.00")) > 0 || classificacao.startsWith("B")) niveisExigidos = 2;
            else niveisExigidos = 1;
        }

        // Parecer automático
        List<String> pontosFortes = new ArrayList<>();
        List<String> pontosAtencao = new ArrayList<>();
        List<String> condicoes = new ArrayList<>();

        if (score >= 700) pontosFortes.add("Score de crédito elevado (" + score + " pontos), indicando excelente histórico de pontualidade.");
        if (tempoMeses >= 24) pontosFortes.add("Tempo de atividade sólido de " + tempoMeses + " meses no setor " + (cliente.getAtividadeRemuneratoria() != null ? cliente.getAtividadeRemuneratoria() : "de atuação") + ".");
        if (coberturaGarantias.compareTo(CEM) >= 0) pontosFortes.add("Garantias oferecidas cobrem " + fmt.num(coberturaGarantias, 1) + "% do valor financiado.");

        if (endividamentoProjetado.compareTo(new BigDecimal("30.0")) > 0) pontosAtencao.add("Endividamento projetado de " + fmt.num(endividamentoProjetado, 1) + "% da receita mensal.");
        if (restricaoCritica) pontosAtencao.add("Apontamento de restrição/inadimplência na base cadastral ou mercado.");
        if (coberturaGarantias.compareTo(new BigDecimal("80.0")) < 0) pontosAtencao.add("Cobertura de garantias abaixo de 100% da operação.");
        for (String a : alertas) pontosAtencao.add("Desenquadramento na linha: " + a);

        if ("APROVADO_COM_RESSALVA".equals(recomendacao)) {
            condicoes.add("Exigência de avalista solidário com renda comprovada ou reforço de garantia real.");
            condicoes.add("Manutenção de reciprocidade bancária e domicílio bancário das vendas.");
        } else if ("REPROVADO".equals(recomendacao)) {
            condicoes.add("Regularização prévia dos apontamentos restritivos para reanálise.");
        } else {
            condicoes.add("Operação aprovada nas condições padrão da linha de crédito.");
        }

        String parecerTexto = "Proposta avaliada com pontuação técnica de " + pontuacaoFinal
            + " pontos, enquadrada na faixa " + classificacao
            + ". Capacidade de pagamento estimada em R$ " + fmt.moeda(capacidadePagamento)
            + " com parcela de R$ " + fmt.moeda(prestacaoInicial)
            + ". Recomendação do motor: " + recomendacao + ".";

        // Persistir Analise e atualizar Proposta
        Analise analise = analiseRepository.findByPropostaId(proposta.getId()).orElseGet(Analise::new);
        analise.setProposta(proposta);
        analise.setCapacidadePagamento(FormatUtils.round2(capacidadePagamento));
        analise.setLiquidez(FormatUtils.round4(liquidez));
        analise.setSolvencia(FormatUtils.round4(solvencia));
        analise.setEndividamentoProjetado(FormatUtils.round2(endividamentoProjetado));
        analise.setPerdaEsperadaEstimada(perdaEsperada);
        analise.setPontuacaoFinal(pontuacaoFinal);
        analise.setClassificacaoRisco(classificacao);
        analise.setRecomendacao(recomendacao);
        analise.setParecerTecnico(parecerTexto);
        analise.setPontosFortes(String.join("\n", pontosFortes));
        analise.setPontosAtencao(String.join("\n", pontosAtencao));
        analise.setCondicoesRecomendadas(String.join("\n", condicoes));
        analise.setDataAnalise(LocalDateTime.now());
        analise = analiseRepository.save(analise);

        proposta.setPrestacaoInicial(prestacaoInicial);
        proposta.setTotalJuros(simulacao.dto().totalJuros());
        proposta.setValorTotalOperacao(simulacao.dto().valorTotalOperacao());
        proposta.setCapacidadePagamento(FormatUtils.round2(capacidadePagamento));
        proposta.setEndividamentoProjetado(FormatUtils.round2(endividamentoProjetado));
        proposta.setPerdaEsperadaEstimada(perdaEsperada);
        proposta.setPontuacaoFinal(pontuacaoFinal);
        boolean podeAtualizarAlcada = proposta.getStatus() == StatusProposta.EM_ANALISE
            && (proposta.getId() == null || !votoRepository.existsByPropostaId(proposta.getId()));
        if (podeAtualizarAlcada) {
            proposta.setNivelVotacaoExigido(niveisExigidos);
        }
        proposta.setClassificacaoRisco(parseGrade(classificacao));
        proposta.setRecomendacaoMotor(parseStatus(recomendacao));
        proposta.setParecerTecnico(parecerTexto);
        propostaRepository.save(proposta);

        List<FatorAvaliado> fatores = List.of(
            new FatorAvaliado("Histórico de Crédito (Score)", score + " pts", round100(wScore[0]), wScore[1] > 0 ? sitScore : "Inativo", wScore[1] > 0),
            new FatorAvaliado("Capacidade de Pagamento", "R$ " + fmt.moeda(capacidadePagamento), round100(wCap[0]), wCap[1] > 0 ? sitCapacidade : "Inativo", wCap[1] > 0),
            new FatorAvaliado("Índice de Endividamento", fmt.num(endividamentoProjetado, 1) + "%", round100(wEndiv[0]), wEndiv[1] > 0 ? sitEndiv : "Inativo", wEndiv[1] > 0),
            new FatorAvaliado("Garantias Oferecidas", fmt.num(coberturaGarantias, 1) + "%", round100(wGar[0]), wGar[1] > 0 ? sitGarantia : "Inativo", wGar[1] > 0),
            new FatorAvaliado("Tempo de Atividade / Setor", tempoMeses + " meses", round100(wTempo[0]), wTempo[1] > 0 ? sitTempo : "Inativo", wTempo[1] > 0)
        );

        return new AnaliseCompletaResult(
            analise, simulacao, pontuacaoFinal, classificacao, recomendacao, niveisExigidos,
            FormatUtils.round2(capacidadePagamento), FormatUtils.round2(endividamentoProjetado),
            FormatUtils.round2(coberturaGarantias), FormatUtils.round4(liquidez), FormatUtils.round4(solvencia),
            perdaEsperada, alertas, fatores
        );
    }

    private double[] resolveWeight(Map<String, PesoIndicador> map, String code, double defWeight) {
        PesoIndicador reg = map.get(code);
        if (reg == null) return new double[]{defWeight, 1.0};
        if (!Boolean.TRUE.equals(reg.getAtivo())) return new double[]{0.0, 0.0};
        return new double[]{reg.getPeso().doubleValue(), 1.0};
    }

    private double round100(double v) {
        return Math.round(v * 10000.0) / 100.0;
    }

    private ClassificacaoRisco parseGrade(String clas) {
        if (clas == null || clas.isBlank()) return ClassificacaoRisco.D;
        return switch (clas.trim().substring(0, 1).toUpperCase(Locale.ROOT)) {
            case "A" -> ClassificacaoRisco.A;
            case "B" -> ClassificacaoRisco.B;
            case "C" -> ClassificacaoRisco.C;
            default -> ClassificacaoRisco.D;
        };
    }

    private StatusProposta parseStatus(String rec) {
        try {
            return StatusProposta.valueOf(rec);
        } catch (Exception e) {
            return StatusProposta.EM_ANALISE;
        }
    }

    private BigDecimal safe(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
