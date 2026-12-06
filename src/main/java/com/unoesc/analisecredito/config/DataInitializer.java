package com.unoesc.analisecredito.config;

import com.unoesc.analisecredito.domain.entity.*;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import com.unoesc.analisecredito.repository.*;
import com.unoesc.analisecredito.service.AnaliseMotorCompletoService;
import com.unoesc.analisecredito.service.PasswordService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Popula a base de dados MySQL com o conjunto completo de demonstração
 * equivalente ao comando {@code popular_dados.py} do projeto original.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AgenciaRepository agenciaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordService passwordService;
    private final TaxaMercadoRepository taxaRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final LinhaCreditoRepository linhaRepository;
    private final ParametroCreditoRepository parametroRepository;
    private final PesoIndicadorRepository pesoRepository;
    private final FaixaDecisaoRepository faixaRepository;
    private final RegraAlcadaRepository regraAlcadaRepository;
    private final ClienteRepository clienteRepository;
    private final OperacaoCreditoRepository operacaoRepository;
    private final GarantiaRepository garantiaRepository;
    private final PropostaCreditoRepository propostaRepository;
    private final DocumentoPropostaRepository documentoRepository;
    private final VotoAnaliseRepository votoRepository;
    private final AnaliseMotorCompletoService motorCompletoService;

    public DataInitializer(
            AgenciaRepository agenciaRepository,
            UsuarioRepository usuarioRepository,
            PasswordService passwordService,
            TaxaMercadoRepository taxaRepository,
            TipoDocumentoRepository tipoDocumentoRepository,
            LinhaCreditoRepository linhaRepository,
            ParametroCreditoRepository parametroRepository,
            PesoIndicadorRepository pesoRepository,
            FaixaDecisaoRepository faixaRepository,
            RegraAlcadaRepository regraAlcadaRepository,
            ClienteRepository clienteRepository,
            OperacaoCreditoRepository operacaoRepository,
            GarantiaRepository garantiaRepository,
            PropostaCreditoRepository propostaRepository,
            DocumentoPropostaRepository documentoRepository,
            VotoAnaliseRepository votoRepository,
            AnaliseMotorCompletoService motorCompletoService) {
        this.agenciaRepository = agenciaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordService = passwordService;
        this.taxaRepository = taxaRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.linhaRepository = linhaRepository;
        this.parametroRepository = parametroRepository;
        this.pesoRepository = pesoRepository;
        this.faixaRepository = faixaRepository;
        this.regraAlcadaRepository = regraAlcadaRepository;
        this.clienteRepository = clienteRepository;
        this.operacaoRepository = operacaoRepository;
        this.garantiaRepository = garantiaRepository;
        this.propostaRepository = propostaRepository;
        this.documentoRepository = documentoRepository;
        this.votoRepository = votoRepository;
        this.motorCompletoService = motorCompletoService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0 && agenciaRepository.count() > 0) {
            return;
        }

        log.info("Populando base completa de demonstração (agências, usuários, linhas, parâmetros, taxas, clientes e propostas)...");

        // 1. Agências
        Agencia agMatriz = getOrCreateAgencia("0001", "Agência Matriz - Chapecó", "Chapecó", "SC");
        Agencia agCentro = getOrCreateAgencia("0002", "Agência Centro - Joaçaba", "Joaçaba", "SC");
        Agencia agAgro = getOrCreateAgencia("0003", "Agência Agronegócios - Xanxerê", "Xanxerê", "SC");
        Set<Agencia> todasAgencias = new HashSet<>(List.of(agMatriz, agCentro, agAgro));

        // 2. Usuários (mesmas credenciais do sistema original: senha 123456)
        Usuario admin = createOrGetUser("admin", "Administrador", "Geral", "admin@instituicao.com", 4, "Administrador Geral", "TI", true, todasAgencias);
        Usuario joao = createOrGetUser("joao.silva", "João", "Silva", "joao.silva@instituicao.com", 1, "Analista de Crédito", "Crédito", false, todasAgencias);
        Usuario maria = createOrGetUser("maria.oliveira", "Maria", "Oliveira", "maria.oliveira@instituicao.com", 2, "Gerente de Alçada", "Crédito", false, todasAgencias);
        Usuario carlos = createOrGetUser("carlos.santos", "Carlos", "Santos", "carlos.santos@instituicao.com", 3, "Superintendente Regional", "Superintendência", false, todasAgencias);
        Usuario ana = createOrGetUser("ana.costa", "Ana", "Costa", "ana.costa@instituicao.com", 4, "Diretora de Crédito e Risco", "Diretoria", false, todasAgencias);

        // 3. Taxas de Mercado
        createOrGetTaxa("CDI", "Taxa de Mercado", "Banco Central do Brasil", "13.15", "a.a.");
        createOrGetTaxa("Selic", "Taxa Básica", "Banco Central do Brasil", "13.25", "a.a.");
        createOrGetTaxa("IPCA", "Índice de Inflação", "IBGE", "4.12", "a.a.");
        createOrGetTaxa("TR", "Taxa Referencial", "Banco Central do Brasil", "0.11", "a.m.");
        createOrGetTaxa("TJLP", "Taxa de Longo Prazo", "BNDES", "6.53", "a.a.");

        // 4. Catálogo inicial de Tipos de Documento
        String[][] tiposDocs = {
            {"Contrato Social / Estatuto Atualizado", "Cadastral", "12 meses"},
            {"Cartão CNPJ e Inscrição Estadual", "Cadastral", "30 dias"},
            {"RG e CPF", "Cadastral", "Vigente"},
            {"Comprovante de Residência", "Cadastral", "90 dias"},
            {"Balanço Patrimonial e DRE (Últimos 2 anos)", "Financeiro", "Exercício Fiscal"},
            {"Comprovante de Renda", "Financeiro", "90 dias"},
            {"Declaração de Imposto de Renda (IRPF/IRPJ)", "Fiscal", "Exercício Vigente"},
            {"Certidão Negativa de Débitos", "Jurídico", "30 dias"},
            {"Matrícula Atualizada do Imóvel", "Garantia Real", "30 dias"},
            {"Laudo de Avaliação", "Técnico", "6 meses"}
        };
        for (String[] td : tiposDocs) {
            if (!tipoDocumentoRepository.existsByNomeIgnoreCase(td[0])) {
                tipoDocumentoRepository.save(new TipoDocumento(td[0], td[1], td[2]));
            }
        }

        // 5. Linhas de Crédito, Parâmetros, Pesos, Faixas e Regras de Alçada
        Map<String, LinhaCredito> linhas = new LinkedHashMap<>();
        linhas.put("Crédito Rural", createLinhaCompleta("Crédito Rural", "Rural", "Custeio agrícola e pecuário para produtores cooperados", "1.20", 24, "10000", "2000000"));
        linhas.put("Financiamento de Veículos", createLinhaCompleta("Financiamento de Veículos", "Veículos", "Aquisição de veículos e frotas leves e pesadas", "1.65", 48, "15000", "350000"));
        linhas.put("Capital de Giro", createLinhaCompleta("Capital de Giro", "Empresarial", "Suporte a fluxo de caixa para médias e pequenas empresas", "1.85", 36, "20000", "1000000"));
        linhas.put("Crédito Habitacional", createLinhaCompleta("Crédito Habitacional", "Imobiliário", "Financiamento imobiliário residencial e comercial", "0.95", 360, "50000", "3000000"));
        linhas.put("Crédito Consignado", createLinhaCompleta("Crédito Consignado", "Pessoal", "Empréstimo consignado com desconto em folha", "1.40", 72, "1000", "100000"));

        // 6. Clientes de demonstração (conforme wireframes)
        Map<String, Cliente> clientes = new LinkedHashMap<>();
        clientes.put("123.456.789-00", createOrGetCliente("João da Silva", "123.456.789-00", TipoPessoa.PF, "25000", "15000", "350000", "120000", 720, "B", "Produtor Rural e Engenheiro", 60, "32000"));
        clientes.put("12.345.678/0001-90", createOrGetCliente("Construtora Alfa LTDA", "12.345.678/0001-90", TipoPessoa.PJ, "180000", "110000", "1800000", "450000", 810, "A", "Construção Civil", 120, "210000"));
        clientes.put("987.654.321-00", createOrGetCliente("Maria Souza", "987.654.321-00", TipoPessoa.PF, "12000", "7000", "180000", "45000", 680, "B", "Comerciante Varejista", 36, "15000"));
        clientes.put("12.345.678/0002-80", createOrGetCliente("Agropecuária Boa Vista", "12.345.678/0002-80", TipoPessoa.PJ, "95000", "55000", "950000", "220000", 750, "A", "Pecuária e Grãos", 84, "110000"));
        clientes.put("98.765.432/0001-10", createOrGetCliente("Transportes Rápidos LTDA", "98.765.432/0001-10", TipoPessoa.PJ, "80000", "52000", "600000", "210000", 620, "C", "Logística e Cargas", 48, "85000"));
        clientes.put("11.222.333/0001-44", createOrGetCliente("Comércio São Miguel LTDA", "11.222.333/0001-44", TipoPessoa.PJ, "65000", "45000", "400000", "180000", 590, "C", "Supermercado", 30, "70000"));
        clientes.put("456.789.123-00", createOrGetCliente("José Pereira", "456.789.123-00", TipoPessoa.PF, "18000", "10000", "250000", "60000", 710, "B", "Servidor Público", 96, "22000"));
        clientes.put("22.333.444/0001-55", createOrGetCliente("Indústria Beta LTDA", "22.333.444/0001-55", TipoPessoa.PJ, "350000", "210000", "3200000", "800000", 790, "A", "Metalurgia", 140, "400000"));
        clientes.put("111.222.333-00", createOrGetCliente("Carlos Almeida", "111.222.333-00", TipoPessoa.PF, "8500", "5000", "120000", "30000", 640, "C", "Profissional Autônomo", 24, "9500"));
        clientes.put("33.444.555/0001-77", createOrGetCliente("Serviços Horizonte LTDA", "33.444.555/0001-77", TipoPessoa.PJ, "120000", "75000", "800000", "260000", 730, "B", "Serviços de Manutenção", 72, "130000"));

        // 7. Propostas de demonstração (PROP-0001 a PROP-0015)
        Object[][] propostasSetup = {
            {"PROP-0001", "123.456.789-00", "Crédito Rural", "100000.00", 24, SistemaAmortizacao.PRICE, "Penhor agrícola", "120000.00", StatusProposta.EM_ANALISE, 2},
            {"PROP-0002", "12.345.678/0001-90", "Capital de Giro", "250000.00", 36, SistemaAmortizacao.PRICE, "Aval / Fiança", "300000.00", StatusProposta.APROVADO, 3},
            {"PROP-0003", "987.654.321-00", "Crédito Consignado", "30000.00", 36, SistemaAmortizacao.PRICE, "", "0.00", StatusProposta.APROVADO, 1},
            {"PROP-0004", "12.345.678/0002-80", "Crédito Rural", "180000.00", 24, SistemaAmortizacao.PRICE, "Penhor agrícola", "200000.00", StatusProposta.APROVADO_COM_RESSALVA, 2},
            {"PROP-0005", "98.765.432/0001-10", "Financiamento de Veículos", "150000.00", 48, SistemaAmortizacao.PRICE, "Alienação Fiduciária", "150000.00", StatusProposta.EM_ANALISE, 2},
            {"PROP-0006", "33.444.555/0001-77", "Capital de Giro", "500000.00", 60, SistemaAmortizacao.PRICE, "Hipoteca", "600000.00", StatusProposta.APROVADO_COM_RESSALVA, 3},
            {"PROP-0007", "111.222.333-00", "Crédito Consignado", "30000.00", 12, SistemaAmortizacao.PRICE, "", "0.00", StatusProposta.APROVADO, 1},
            {"PROP-0008", "22.333.444/0001-55", "Crédito Rural", "1200000.00", 84, SistemaAmortizacao.SAC, "Hipoteca", "1500000.00", StatusProposta.EM_ANALISE, 4},
            {"PROP-0009", "456.789.123-00", "Crédito Consignado", "70000.00", 48, SistemaAmortizacao.PRICE, "", "0.00", StatusProposta.APROVADO, 2},
            {"PROP-0010", "11.222.333/0001-44", "Capital de Giro", "120000.00", 24, SistemaAmortizacao.PRICE, "Aval / Fiança", "120000.00", StatusProposta.REPROVADO, 2},
            {"PROP-0011", "98.765.432/0001-10", "Financiamento de Veículos", "180000.00", 60, SistemaAmortizacao.PRICE, "Alienação Fiduciária", "180000.00", StatusProposta.APROVADO, 2},
            {"PROP-0012", "12.345.678/0002-80", "Crédito Rural", "250000.00", 36, SistemaAmortizacao.PRICE, "Penhor agrícola", "250000.00", StatusProposta.REPROVADO, 3},
            {"PROP-0013", "987.654.321-00", "Crédito Consignado", "50000.00", 36, SistemaAmortizacao.PRICE, "", "0.00", StatusProposta.REPROVADO, 1},
            {"PROP-0014", "123.456.789-00", "Crédito Habitacional", "350000.00", 240, SistemaAmortizacao.SAC, "Hipoteca", "450000.00", StatusProposta.APROVADO_COM_RESSALVA, 3},
            {"PROP-0015", "12.345.678/0001-90", "Capital de Giro", "800000.00", 48, SistemaAmortizacao.PRICE, "Hipoteca", "1000000.00", StatusProposta.APROVADO, 3}
        };

        for (Object[] row : propostasSetup) {
            String numProp = (String) row[0];
            if (propostaRepository.existsByNumeroProposta(numProp)) continue;

            Cliente c = clientes.get((String) row[1]);
            LinhaCredito linha = linhas.get((String) row[2]);
            BigDecimal val = new BigDecimal((String) row[3]);
            int prazo = (Integer) row[4];
            SistemaAmortizacao sist = (SistemaAmortizacao) row[5];
            String garTipo = (String) row[6];
            BigDecimal garVal = new BigDecimal((String) row[7]);
            StatusProposta st = (StatusProposta) row[8];
            int niv = (Integer) row[9];

            OperacaoCredito op = new OperacaoCredito();
            op.setNumeroContrato("CTR-2025-" + numProp.substring(numProp.length() - 4));
            op.setCliente(c);
            op.setLinhaCredito(linha);
            op.setAgencia(agMatriz);
            op.setValorFinanciado(val);
            op.setTaxaJuros(new BigDecimal("1.50"));
            op.setPrazoMeses(prazo);
            op.setSistemaAmortizacao(sist);
            op.setCarenciaMeses(0);
            op.setFinalidade("Operação vinculada a " + linha.getNome());
            op = operacaoRepository.save(op);

            if (!garTipo.isEmpty() && garVal.compareTo(BigDecimal.ZERO) > 0) {
                Garantia g = new Garantia();
                g.setOperacao(op);
                g.setTipoGarantia(garTipo);
                g.setValorGarantia(garVal);
                g.setPercentualCobertura(garVal.divide(val, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
                garantiaRepository.save(g);
            }

            PropostaCredito p = new PropostaCredito();
            p.setNumeroProposta(numProp);
            p.setOperacao(op);
            p.setCliente(c);
            p.setLinhaCredito(linha);
            p.setValorSolicitado(val);
            p.setTaxaJurosMensal(new BigDecimal("1.50"));
            p.setPrazoMeses(prazo);
            p.setSistemaAmortizacao(sist);
            p.setValorGarantia(garVal);
            p.setTipoGarantia(garTipo.isEmpty() ? null : garTipo);
            p.setFinalidade("Operação vinculada a " + linha.getNome());
            p.setStatus(st);
            p.setNivelVotacaoExigido(niv);
            if (st == StatusProposta.APROVADO || st == StatusProposta.APROVADO_COM_RESSALVA) {
                p.setValorAprovado(val);
                p.setDataConclusao(LocalDateTime.now());
            } else if (st == StatusProposta.REPROVADO) {
                p.setDataConclusao(LocalDateTime.now());
            }
            p = propostaRepository.save(p);

            motorCompletoService.executarAnaliseCompleta(p);
            p.setStatus(st);
            propostaRepository.save(p);

            // Checklist de documentos padrão
            for (String td : List.of("RG e CPF", "Comprovante de Residência", "Comprovante de Renda", "Declaração de IR", "Matrícula do Imóvel")) {
                DocumentoProposta d = new DocumentoProposta();
                d.setProposta(p);
                d.setTipoDocumento(td);
                d.setStatus("EMITIDO");
                d.setObrigatorio(true);
                documentoRepository.save(d);
            }

            // Votos simulados completos (Melhor de 3: 2 votos por nível de alçada exigido)
            if (st == StatusProposta.APROVADO || st == StatusProposta.APROVADO_COM_RESSALVA) {
                String decisao = st.name();
                String msgBase = st == StatusProposta.APROVADO
                    ? "Parecer favorável. Capacidade financeira e política de risco comprovadas."
                    : "Aprovado com ressalva: exigir garantia adicional ou aval solidário.";
                saveSeedVote(p, joao, 1, decisao, "Nível 1: " + msgBase);
                saveSeedVote(p, admin, 1, decisao, "De acordo com a análise técnica Nível 1.");
                if (niv >= 2) {
                    saveSeedVote(p, maria, 2, decisao, "Nível 2: " + msgBase);
                    saveSeedVote(p, admin, 2, decisao, "Alçada gerencial Nível 2 deferida.");
                }
                if (niv >= 3) {
                    saveSeedVote(p, carlos, 3, decisao, "Nível 3: " + msgBase);
                    saveSeedVote(p, admin, 3, decisao, "Comitê Regional Nível 3 deferido.");
                }
                if (niv >= 4) {
                    saveSeedVote(p, ana, 4, decisao, "Nível 4: " + msgBase);
                    saveSeedVote(p, admin, 4, decisao, "Diretoria Executiva Nível 4 deferida.");
                }
            } else if (st == StatusProposta.REPROVADO) {
                saveSeedVote(p, joao, 1, "REPROVADO", "Proposta fora das políticas de risco e comprometimento de receita.");
                saveSeedVote(p, maria, 1, "REPROVADO", "Reprovação confirmada em segunda revisão.");
            }
        }

        log.info("Dados iniciais completos criados com sucesso no banco de dados!");
    }

    private void saveSeedVote(PropostaCredito p, Usuario u, int nivel, String voto, String parecer) {
        if (!votoRepository.existsByPropostaIdAndNivelVotacaoAndUsuarioId(p.getId(), nivel, u.getId())) {
            VotoAnalise v = new VotoAnalise();
            v.setProposta(p);
            v.setUsuario(u);
            v.setNivelVotacao(nivel);
            v.setVoto(voto);
            v.setParecer(parecer);
            v.setDataVoto(LocalDateTime.now());
            votoRepository.save(v);
        }
    }

    private Agencia getOrCreateAgencia(String codigo, String nome, String cidade, String uf) {
        return agenciaRepository.findByCodigo(codigo)
            .orElseGet(() -> agenciaRepository.save(new Agencia(codigo, nome, cidade, uf)));
    }

    private Usuario createOrGetUser(String username, String first, String last, String email, int nivel, String cargo, String setor, boolean isAdmin, Set<Agencia> agencias) {
        return usuarioRepository.findByUsername(username).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setUsername(username);
            u.setPasswordHash(passwordService.hash("123456"));
            u.setFirstName(first);
            u.setLastName(last);
            u.setEmail(email);
            u.setActive(true);
            u.setSuperuser(isAdmin);
            u.setCargo(cargo);
            u.setSetor(setor);
            u.setNivelVotacaoAutorizado(nivel);
            u.setPodeCadastrarProposta(true);
            u.setPodeAnalisarProposta(true);
            u.setPodeConsultarHistorico(true);
            u.setPodeGerenciarParametros(isAdmin || nivel >= 3);
            u.setPodeGerenciarInstituicao(isAdmin || nivel >= 3);
            u.setPodeGerenciarUsuarios(isAdmin);
            u.setAgencias(new HashSet<>(agencias));
            return usuarioRepository.save(u);
        });
    }

    private void createOrGetTaxa(String nome, String tipo, String fonte, String val, String per) {
        if (taxaRepository.findByNome(nome).isEmpty()) {
            TaxaMercado t = new TaxaMercado();
            t.setNome(nome);
            t.setTipo(tipo);
            t.setFonte(fonte);
            t.setValorAtual(new BigDecimal(val));
            t.setPeriodicidade(per);
            t.setAtivo(true);
            taxaRepository.save(t);
        }
    }

    private LinhaCredito createLinhaCompleta(String nome, String cat, String desc, String taxa, int prazoMax, String vMin, String vMax) {
        LinhaCredito linha = linhaRepository.findAllByOrderByNomeAsc().stream()
            .filter(l -> l.getNome().equalsIgnoreCase(nome))
            .findFirst()
            .orElseGet(() -> {
                LinhaCredito l = new LinhaCredito();
                l.setNome(nome);
                l.setCategoria(cat);
                l.setDescricao(desc);
                l.setTaxaJurosMinima(new BigDecimal(taxa));
                l.setTaxaJurosMaxima(new BigDecimal(taxa).add(new BigDecimal("3.00")));
                l.setPrazoMinimoMeses(1);
                l.setPrazoMaximoMeses(prazoMax);
                l.setValorMinimoOperacao(new BigDecimal(vMin));
                l.setValorMaximoOperacao(new BigDecimal(vMax));
                l.setScoreMinimo(500);
                l.setEndividamentoMaximoPercentual(new BigDecimal("35.00"));
                l.setSistemaAmortizacaoPadrao(SistemaAmortizacao.PRICE);
                l.setAtiva(true);
                return linhaRepository.save(l);
            });

        ParametroCredito param = parametroRepository.findFirstByLinhaCreditoIdAndAtivoTrue(linha.getId()).orElseGet(() -> {
            ParametroCredito p = new ParametroCredito();
            p.setLinhaCredito(linha);
            p.setTaxaJurosMinima(new BigDecimal(taxa));
            p.setTaxaJurosMaxima(new BigDecimal(taxa).add(new BigDecimal("3.00")));
            p.setPrazoMinimoMeses(1);
            p.setPrazoMaximoMeses(prazoMax);
            p.setCarenciaMinimaMeses(0);
            p.setCarenciaMaximaMeses(6);
            p.setSistemasAmortizacaoAceitos("SAC_PRE,PRICE");
            p.setValorMinimoOperacao(new BigDecimal(vMin));
            p.setValorMaximoOperacao(new BigDecimal(vMax));
            p.setEndividamentoMaximo(new BigDecimal("0.3500"));
            p.setCoberturaMinimaGarantia(new BigDecimal("100.00"));
            p.setScoreMinimo(500);
            p.setRatingMinimo("C");
            p.setAtivo(true);
            return parametroRepository.save(p);
        });

        String[][] pesos = {
            {"score", "0.2500", "POSITIVO"},
            {"capacidade_pagamento", "0.2500", "POSITIVO"},
            {"endividamento", "0.2000", "NEGATIVO"},
            {"garantias", "0.1500", "POSITIVO"},
            {"tempo_relacionamento", "0.1500", "POSITIVO"}
        };
        for (String[] pw : pesos) {
            if (pesoRepository.findByParametroIdAndIndicador(param.getId(), pw[0]).isEmpty()) {
                PesoIndicador pi = new PesoIndicador();
                pi.setParametro(param);
                pi.setIndicador(pw[0]);
                pi.setPeso(new BigDecimal(pw[1]));
                pi.setSentido(pw[2]);
                pi.setAtivo(true);
                pesoRepository.save(pi);
            }
        }

        String[][] faixas = {
            {"80.00", "100.00", "A - Risco Baixo", "APROVADO"},
            {"65.00", "79.99", "B - Risco Moderado", "APROVADO"},
            {"45.00", "64.99", "C - Risco Alto", "APROVADO_COM_RESSALVA"},
            {"0.00", "44.99", "D - Risco Crítico", "REPROVADO"}
        };
        for (String[] fx : faixas) {
            if (faixaRepository.findByParametroIdAndClassificacao(param.getId(), fx[2]).isEmpty()) {
                FaixaDecisao fd = new FaixaDecisao();
                fd.setParametro(param);
                fd.setPontuacaoMinima(new BigDecimal(fx[0]));
                fd.setPontuacaoMaxima(new BigDecimal(fx[1]));
                fd.setClassificacao(fx[2]);
                fd.setResultadoSugerido(fx[3]);
                faixaRepository.save(fd);
            }
        }

        if (regraAlcadaRepository.findByLinhaCreditoIdOrderByNiveisExigidosAscValorMinimoAsc(linha.getId()).isEmpty()) {
            String[][] alcadas = {
                {"Operações até R$ 50 mil", "0", "50000", "1"},
                {"Operações de R$ 50 mil a R$ 200 mil", "50001", "200000", "2"},
                {"Operações de R$ 200 mil a R$ 1 milhão", "200001", "1000000", "3"},
                {"Operações acima de R$ 1 milhão", "1000001", "10000000", "4"}
            };
            for (String[] al : alcadas) {
                RegraAlcada r = new RegraAlcada();
                r.setLinhaCredito(linha);
                r.setDescricao(al[0]);
                r.setValorMinimo(new BigDecimal(al[1]));
                r.setValorMaximo(new BigDecimal(al[2]));
                r.setNiveisExigidos(Integer.parseInt(al[3]));
                r.setAtivo(true);
                regraAlcadaRepository.save(r);
            }
        }

        return linha;
    }

    private Cliente createOrGetCliente(String nome, String doc, TipoPessoa tp, String renda, String desp, String pat, String endiv, int score, String rating, String ativ, int tempo, String mov) {
        return clienteRepository.findByCpfCnpj(doc).orElseGet(() -> {
            Cliente c = new Cliente();
            c.setNome(nome);
            c.setCpfCnpj(doc);
            c.setTipoPessoa(tp);
            c.setRendaMensal(new BigDecimal(renda));
            c.setDespesaMensal(new BigDecimal(desp));
            c.setPatrimonioTotal(new BigDecimal(pat));
            c.setEndividamentoAtual(new BigDecimal(endiv));
            c.setScore(score);
            c.setRating(rating);
            c.setAtividadeRemuneratoria(ativ);
            c.setTempoAtividadeMeses(tempo);
            c.setMovimentacaoMediaMensal(new BigDecimal(mov));
            c.setInadimplenciaInterna(false);
            c.setInadimplenciaMercado(false);
            return clienteRepository.save(c);
        });
    }
}
