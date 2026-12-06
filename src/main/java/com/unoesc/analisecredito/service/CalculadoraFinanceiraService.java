package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.dto.ParcelaSimulacaoDTO;
import com.unoesc.analisecredito.dto.SimulacaoFinanceiraResponseDTO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço responsável pelos cálculos financeiros do sistema:
 * <ul>
 *     <li>Amortização pela Tabela Price (parcelas fixas)</li>
 *     <li>Amortização pelo Sistema SAC (amortização constante)</li>
 *     <li>Taxa anual equivalente, CET estimado, IOF e seguro estimados</li>
 * </ul>
 */
@Service
public class CalculadoraFinanceiraService {

    private static final MathContext MC = new MathContext(12, RoundingMode.HALF_UP);
    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal ALIQUOTA_IOF_ESTIMADA = new BigDecimal("0.012");
    private static final BigDecimal ALIQUOTA_SEGURO_ESTIMADA = new BigDecimal("0.008");
    private static final BigDecimal SPREAD_CET_ANUAL = new BigDecimal("0.76");

    /**
     * Executa a simulação financeira gerando todas as parcelas e indicadores de custo.
     *
     * @param valorFinanciado Valor principal financiado (PV)
     * @param taxaMensalPerc  Taxa de juros mensal em percentual (ex.: 1.50 para 1,50% a.m.)
     * @param prazoMeses      Número de parcelas mensais (n)
     * @param sistema         Sistema de amortização (PRICE ou SAC)
     * @return Estrutura completa com resumo financeiro e cronograma de parcelas
     */
    public SimulacaoFinanceiraResponseDTO simular(
            BigDecimal valorFinanciado,
            BigDecimal taxaMensalPerc,
            int prazoMeses,
            SistemaAmortizacao sistema) {

        BigDecimal pv = arredondarMoeda(valorFinanciado);
        int n = Math.max(1, prazoMeses);
        SistemaAmortizacao sistemaEfetivo = sistema != null ? sistema : SistemaAmortizacao.PRICE;

        // Converte percentual mensal (ex.: 1.50) para taxa decimal (0.0150)
        BigDecimal i = taxaMensalPerc.divide(CEM, MC);

        List<ParcelaSimulacaoDTO> parcelas = new ArrayList<>(n);
        BigDecimal saldo = pv;
        BigDecimal totalJuros = BigDecimal.ZERO;
        BigDecimal totalAmortizacao = BigDecimal.ZERO;
        LocalDate dataBase = LocalDate.now();

        if (sistemaEfetivo == SistemaAmortizacao.PRICE) {
            // Fórmula Price: PMT = PV * [i * (1 + i)^n] / [(1 + i)^n - 1]
            BigDecimal pmt;
            if (i.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal fator = BigDecimal.ONE.add(i, MC).pow(n, MC);
                pmt = pv.multiply(i.multiply(fator, MC), MC)
                    .divide(fator.subtract(BigDecimal.ONE, MC), MC);
                pmt = arredondarMoeda(pmt);
            } else {
                pmt = arredondarMoeda(pv.divide(BigDecimal.valueOf(n), MC));
            }

            for (int k = 1; k <= n; k++) {
                LocalDate vencimento = dataBase.plusMonths(k);
                BigDecimal juros = arredondarMoeda(saldo.multiply(i, MC));
                BigDecimal amortizacao;
                BigDecimal prestacao;

                if (k == n) {
                    amortizacao = saldo;
                    prestacao = arredondarMoeda(amortizacao.add(juros));
                } else {
                    amortizacao = pmt.subtract(juros);
                    if (amortizacao.compareTo(saldo) > 0) {
                        amortizacao = saldo;
                    }
                    prestacao = pmt;
                }

                BigDecimal saldoRestante = saldo.subtract(amortizacao).max(BigDecimal.ZERO);
                totalJuros = totalJuros.add(juros);
                totalAmortizacao = totalAmortizacao.add(amortizacao);

                parcelas.add(new ParcelaSimulacaoDTO(
                    k,
                    vencimento,
                    arredondarMoeda(saldo),
                    arredondarMoeda(amortizacao),
                    juros,
                    arredondarMoeda(prestacao),
                    arredondarMoeda(saldoRestante)
                ));
                saldo = saldoRestante;
            }
        } else {
            // Sistema SAC: amortização constante A = PV / n, juros decrescentes sobre o saldo
            BigDecimal amortizacaoConstante = arredondarMoeda(pv.divide(BigDecimal.valueOf(n), MC));

            for (int k = 1; k <= n; k++) {
                LocalDate vencimento = dataBase.plusMonths(k);
                BigDecimal juros = arredondarMoeda(saldo.multiply(i, MC));
                BigDecimal amortizacao = (k == n) ? saldo : amortizacaoConstante.min(saldo);
                BigDecimal prestacao = arredondarMoeda(amortizacao.add(juros));
                BigDecimal saldoRestante = saldo.subtract(amortizacao).max(BigDecimal.ZERO);

                totalJuros = totalJuros.add(juros);
                totalAmortizacao = totalAmortizacao.add(amortizacao);

                parcelas.add(new ParcelaSimulacaoDTO(
                    k,
                    vencimento,
                    arredondarMoeda(saldo),
                    arredondarMoeda(amortizacao),
                    juros,
                    prestacao,
                    arredondarMoeda(saldoRestante)
                ));
                saldo = saldoRestante;
            }
        }

        BigDecimal valorTotal = arredondarMoeda(pv.add(totalJuros));
        BigDecimal iofEstimado = arredondarMoeda(pv.multiply(ALIQUOTA_IOF_ESTIMADA, MC));
        BigDecimal seguroEstimado = arredondarMoeda(pv.multiply(ALIQUOTA_SEGURO_ESTIMADA, MC));

        // Taxa anual equivalente: ((1 + i)^12 - 1) * 100
        BigDecimal taxaAnual = BigDecimal.ONE.add(i, MC)
            .pow(12, MC)
            .subtract(BigDecimal.ONE, MC)
            .multiply(CEM, MC)
            .setScale(4, RoundingMode.HALF_UP);

        BigDecimal cetAnual = taxaAnual.add(SPREAD_CET_ANUAL).setScale(4, RoundingMode.HALF_UP);
        BigDecimal prestacaoInicial = parcelas.isEmpty() ? BigDecimal.ZERO : parcelas.get(0).prestacao();

        return new SimulacaoFinanceiraResponseDTO(
            sistemaEfetivo,
            pv,
            taxaMensalPerc.setScale(4, RoundingMode.HALF_UP),
            taxaAnual,
            cetAnual,
            n,
            prestacaoInicial,
            arredondarMoeda(totalJuros),
            arredondarMoeda(totalAmortizacao),
            valorTotal,
            iofEstimado,
            seguroEstimado,
            parcelas
        );
    }

    public BigDecimal arredondarMoeda(BigDecimal valor) {
        if (valor == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
