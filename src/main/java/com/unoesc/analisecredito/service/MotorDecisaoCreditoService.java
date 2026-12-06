package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.domain.enums.ClassificacaoRisco;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.dto.ResultadoAnaliseRiscoDTO;
import com.unoesc.analisecredito.dto.SimulacaoFinanceiraResponseDTO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Motor de Decisão de Crédito responsável por:
 * <ul>
 *     <li>Calcular a capacidade de pagamento líquida e o endividamento projetado</li>
 *     <li>Estimar a Perda Esperada (EL = EAD * PD * LGD)</li>
 *     <li>Avaliar pontuação ponderada de risco (0 a 100) em 5 pilares</li>
 *     <li>Classificar o risco (A, B, C ou D) e emitir recomendação técnica</li>
 * </ul>
 */
@Service
public class MotorDecisaoCreditoService {

    private static final BigDecimal CEM = new BigDecimal("100");
    private final CalculadoraFinanceiraService calculadoraFinanceiraService;

    public MotorDecisaoCreditoService(CalculadoraFinanceiraService calculadoraFinanceiraService) {
        this.calculadoraFinanceiraService = calculadoraFinanceiraService;
    }

    /**
     * Executa a análise completa de crédito para uma proposta com base no perfil do cliente,
     * parâmetros da linha de crédito e garantias oferecidas.
     */
    public ResultadoAnaliseRiscoDTO avaliar(
            Cliente cliente,
            LinhaCredito linha,
            BigDecimal valorSolicitado,
            BigDecimal taxaJurosMensal,
            int prazoMeses,
            SistemaAmortizacao sistema,
            BigDecimal valorGarantia) {

        BigDecimal garantiaSegura = valorGarantia != null ? valorGarantia : BigDecimal.ZERO;

        // 1. Simulação financeira para obter prestação inicial e custo total
        SimulacaoFinanceiraResponseDTO simulacao = calculadoraFinanceiraService.simular(
            valorSolicitado,
            taxaJurosMensal,
            prazoMeses,
            sistema
        );
        BigDecimal prestacaoInicial = simulacao.prestacaoInicial();

        // 2. Capacidade de pagamento líquida = Renda - Despesas - Endividamento Atual
        BigDecimal renda = safe(cliente.getRendaMensal());
        BigDecimal despesa = safe(cliente.getDespesaMensal());
        BigDecimal endivAtual = safe(cliente.getEndividamentoAtual());
        BigDecimal capacidadePagamento = renda.subtract(despesa).subtract(endivAtual)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP);

        // 3. Endividamento projetado (%) = ((Endividamento Atual + Nova Prestação) / Renda) * 100
        BigDecimal endividamentoProjetado;
        if (renda.compareTo(BigDecimal.ZERO) > 0) {
            endividamentoProjetado = endivAtual.add(prestacaoInicial)
                .divide(renda, 6, RoundingMode.HALF_UP)
                .multiply(CEM)
                .setScale(2, RoundingMode.HALF_UP);
        } else {
            endividamentoProjetado = new BigDecimal("100.00");
        }

        // 4. Cobertura de garantias (%)
        BigDecimal coberturaGarantia = valorSolicitado.compareTo(BigDecimal.ZERO) > 0
            ? garantiaSegura.divide(valorSolicitado, 6, RoundingMode.HALF_UP)
                .multiply(CEM)
                .setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        // 5. Perda Esperada Estimada (EL = EAD * PD * LGD)
        int score = cliente.getScore() != null ? cliente.getScore() : 500;
        BigDecimal pd = calcularProbabilidadeDefault(score);
        BigDecimal mitigacaoGarantia = coberturaGarantia.divide(CEM, 6, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("0.70"));
        BigDecimal lgd = BigDecimal.ONE.subtract(mitigacaoGarantia).max(new BigDecimal("0.20"));
        BigDecimal perdaEsperada = valorSolicitado.multiply(pd).multiply(lgd)
            .setScale(2, RoundingMode.HALF_UP);

        // 6. Pontuação ponderada dos 5 indicadores (pesos somam 1.00)
        double ptsScore = Math.min(100.0, Math.max(0.0, score / 10.0));
        double ptsCapacidade = pontuarCapacidadePagamento(capacidadePagamento, prestacaoInicial);
        double ptsEndividamento = pontuarEndividamento(endividamentoProjetado);
        double ptsGarantias = pontuarGarantias(coberturaGarantia);
        double ptsTempo = pontuarTempoAtividade(cliente.getTempoAtividadeMeses());

        double pontuacaoCalculada = (ptsScore * 0.25)
            + (ptsCapacidade * 0.25)
            + (ptsEndividamento * 0.20)
            + (ptsGarantias * 0.15)
            + (ptsTempo * 0.15);

        // 7. Verificação de alertas de enquadramento e travas restritivas
        List<String> alertas = new ArrayList<>();
        boolean possuiRestricaoGrave = Boolean.TRUE.equals(cliente.getInadimplenciaInterna())
            || Boolean.TRUE.equals(cliente.getInadimplenciaMercado());

        if (Boolean.TRUE.equals(cliente.getInadimplenciaInterna())) {
            alertas.add("Cliente possui inadimplência interna registrada.");
        }
        if (Boolean.TRUE.equals(cliente.getInadimplenciaMercado())) {
            alertas.add("Cliente possui restrição de mercado (SCR/Serasa).");
        }
        if (score < linha.getScoreMinimo()) {
            alertas.add("Score do cliente (" + score + ") abaixo do mínimo da linha (" + linha.getScoreMinimo() + ").");
        }
        if (endividamentoProjetado.compareTo(linha.getEndividamentoMaximoPercentual()) > 0) {
            alertas.add("Endividamento projetado (" + endividamentoProjetado + "%) excede o limite da linha ("
                + linha.getEndividamentoMaximoPercentual() + "%).");
        }
        if (capacidadePagamento.compareTo(prestacaoInicial) < 0) {
            alertas.add("Capacidade de pagamento líquida (R$ " + capacidadePagamento
                + ") inferior à prestação inicial (R$ " + prestacaoInicial + ").");
        }

        if (possuiRestricaoGrave) {
            pontuacaoCalculada = Math.min(pontuacaoCalculada, 35.0);
        }

        BigDecimal pontuacaoFinal = BigDecimal.valueOf(pontuacaoCalculada).setScale(2, RoundingMode.HALF_UP);
        ClassificacaoRisco classificacao = classificarRisco(pontuacaoFinal, possuiRestricaoGrave);
        StatusProposta recomendacao = definirRecomendacao(classificacao, possuiRestricaoGrave, alertas);
        String parecer = montarParecerTecnico(
            classificacao,
            recomendacao,
            pontuacaoFinal,
            capacidadePagamento,
            endividamentoProjetado,
            coberturaGarantia,
            perdaEsperada,
            alertas
        );

        return new ResultadoAnaliseRiscoDTO(
            prestacaoInicial,
            simulacao.totalJuros(),
            simulacao.valorTotalOperacao(),
            capacidadePagamento,
            endividamentoProjetado,
            perdaEsperada,
            pontuacaoFinal,
            classificacao,
            recomendacao,
            parecer
        );
    }

    private BigDecimal calcularProbabilidadeDefault(int score) {
        if (score >= 800) {
            return new BigDecimal("0.015");
        }
        if (score >= 650) {
            return new BigDecimal("0.035");
        }
        if (score >= 500) {
            return new BigDecimal("0.075");
        }
        return new BigDecimal("0.180");
    }

    private double pontuarCapacidadePagamento(BigDecimal capacidade, BigDecimal prestacao) {
        if (prestacao.compareTo(BigDecimal.ZERO) <= 0) {
            return 100.0;
        }
        if (capacidade.compareTo(prestacao.multiply(new BigDecimal("2.0"))) >= 0) {
            return 100.0;
        }
        if (capacidade.compareTo(prestacao) >= 0) {
            return 80.0;
        }
        if (capacidade.compareTo(prestacao.multiply(new BigDecimal("0.7"))) >= 0) {
            return 50.0;
        }
        return 20.0;
    }

    private double pontuarEndividamento(BigDecimal endividamentoProjetado) {
        if (endividamentoProjetado.compareTo(new BigDecimal("25.00")) <= 0) {
            return 100.0;
        }
        if (endividamentoProjetado.compareTo(new BigDecimal("35.00")) <= 0) {
            return 80.0;
        }
        if (endividamentoProjetado.compareTo(new BigDecimal("50.00")) <= 0) {
            return 50.0;
        }
        return 15.0;
    }

    private double pontuarGarantias(BigDecimal coberturaGarantia) {
        if (coberturaGarantia.compareTo(new BigDecimal("130.00")) >= 0) {
            return 100.0;
        }
        if (coberturaGarantia.compareTo(new BigDecimal("100.00")) >= 0) {
            return 85.0;
        }
        if (coberturaGarantia.compareTo(new BigDecimal("50.00")) >= 0) {
            return 55.0;
        }
        return 20.0;
    }

    private double pontuarTempoAtividade(Integer tempoMeses) {
        int meses = tempoMeses != null ? tempoMeses : 0;
        if (meses >= 48) {
            return 100.0;
        }
        if (meses >= 24) {
            return 80.0;
        }
        return 50.0;
    }

    private ClassificacaoRisco classificarRisco(BigDecimal pontuacao, boolean possuiRestricaoGrave) {
        if (possuiRestricaoGrave) {
            return ClassificacaoRisco.D;
        }
        if (pontuacao.compareTo(new BigDecimal("80.00")) >= 0) {
            return ClassificacaoRisco.A;
        }
        if (pontuacao.compareTo(new BigDecimal("65.00")) >= 0) {
            return ClassificacaoRisco.B;
        }
        if (pontuacao.compareTo(new BigDecimal("45.00")) >= 0) {
            return ClassificacaoRisco.C;
        }
        return ClassificacaoRisco.D;
    }

    private StatusProposta definirRecomendacao(
            ClassificacaoRisco risco,
            boolean possuiRestricaoGrave,
            List<String> alertas) {
        if (possuiRestricaoGrave || risco == ClassificacaoRisco.D) {
            return StatusProposta.REPROVADO;
        }
        if (risco == ClassificacaoRisco.A && alertas.isEmpty()) {
            return StatusProposta.APROVADO;
        }
        if (risco == ClassificacaoRisco.B && alertas.isEmpty()) {
            return StatusProposta.APROVADO;
        }
        return StatusProposta.APROVADO_COM_RESSALVA;
    }

    private String montarParecerTecnico(
            ClassificacaoRisco risco,
            StatusProposta recomendacao,
            BigDecimal pontuacao,
            BigDecimal capacidade,
            BigDecimal endividamento,
            BigDecimal cobertura,
            BigDecimal perdaEsperada,
            List<String> alertas) {

        StringBuilder sb = new StringBuilder();
        sb.append("Classificação ").append(risco.name())
          .append(" (").append(risco.getDescricao()).append(") | ")
          .append("Pontuação: ").append(pontuacao).append("/100 | ")
          .append("Recomendação: ").append(recomendacao.getDescricao()).append(". ")
          .append("Capacidade líquida: R$ ").append(capacidade)
          .append(", endividamento projetado: ").append(endividamento).append("%, ")
          .append("cobertura de garantias: ").append(cobertura).append("%, ")
          .append("perda esperada (EL): R$ ").append(perdaEsperada).append(".");

        if (!alertas.isEmpty()) {
            sb.append(" Alertas: ").append(String.join(" ", alertas));
        }
        return sb.toString();
    }

    private BigDecimal safe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
