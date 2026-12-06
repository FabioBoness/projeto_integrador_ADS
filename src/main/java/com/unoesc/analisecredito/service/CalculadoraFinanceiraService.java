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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Serviço responsável pelos cálculos financeiros do sistema (fiel ao módulo {@code calculos.py}):
 * <ul>
 *     <li>Tabela Price (parcelas fixas)</li>
 *     <li>Sistema SAC Pré-fixado, SAC Pós-fixado e SAC legado</li>
 *     <li>Sistema de Pagamento Variável (SPV) com correção por indexador</li>
 *     <li>Carência, taxa anual equivalente, CET anual estimado, IOF e seguro</li>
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
     * Sobrecarga simplificada usada pela API REST e testes unitários.
     */
    public SimulacaoFinanceiraResponseDTO simular(
            BigDecimal valorFinanciado,
            BigDecimal taxaMensalPerc,
            int prazoMeses,
            SistemaAmortizacao sistema) {
        return simularCompleto(valorFinanciado, taxaMensalPerc, prazoMeses, sistema, 0, null, "a.a.", null).dto();
    }

    /**
     * Execução completa da simulação financeira incluindo carência e indexador (SAC_POS / SPV).
     */
    public SimulacaoDetalhada simularCompleto(
            BigDecimal valorFinanciado,
            BigDecimal taxaMensalPerc,
            int prazoMeses,
            SistemaAmortizacao sistema,
            int carenciaMeses,
            BigDecimal indexadorValor,
            String indexadorPeriodicidade,
            String indexadorNome) {

        BigDecimal pv = arredondarMoeda(valorFinanciado);
        int n = Math.max(1, prazoMeses);
        int carencia = Math.max(0, carenciaMeses);
        SistemaAmortizacao sistemaEfetivo = sistema != null ? sistema : SistemaAmortizacao.PRICE;

        BigDecimal iSpread = taxaMensalPerc.divide(CEM, MC);

        BigDecimal iIdx = BigDecimal.ZERO;
        boolean usaIndexador = sistemaEfetivo.exigeIndexador() && indexadorValor != null;
        if (usaIndexador) {
            BigDecimal valIdx = indexadorValor.divide(CEM, MC);
            if ("a.m.".equalsIgnoreCase(indexadorPeriodicidade != null ? indexadorPeriodicidade.trim() : "")) {
                iIdx = valIdx;
            } else {
                double mensal = Math.pow(1.0 + valIdx.doubleValue(), 1.0 / 12.0) - 1.0;
                iIdx = BigDecimal.valueOf(mensal);
            }
        }

        BigDecimal iEfetiva = usaIndexador
            ? BigDecimal.ONE.add(iSpread, MC).multiply(BigDecimal.ONE.add(iIdx, MC), MC).subtract(BigDecimal.ONE, MC)
            : iSpread;

        List<ParcelaSimulacaoDTO> parcelas = new ArrayList<>(n);
        BigDecimal saldo = pv;
        BigDecimal totalJuros = BigDecimal.ZERO;
        BigDecimal totalAmortizacao = BigDecimal.ZERO;
        LocalDate dataBase = LocalDate.now();

        if (sistemaEfetivo == SistemaAmortizacao.PRICE) {
            BigDecimal pmt;
            if (iEfetiva.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal fator = BigDecimal.ONE.add(iEfetiva, MC).pow(n, MC);
                pmt = pv.multiply(iEfetiva.multiply(fator, MC), MC)
                    .divide(fator.subtract(BigDecimal.ONE, MC), MC);
                pmt = arredondarMoeda(pmt);
            } else {
                pmt = arredondarMoeda(pv.divide(BigDecimal.valueOf(n), MC));
            }

            for (int k = 1; k <= n; k++) {
                LocalDate vencimento = dataBase.plusMonths((long) k + carencia);
                BigDecimal juros = arredondarMoeda(saldo.multiply(iEfetiva, MC));
                BigDecimal amortizacao;
                BigDecimal prestacao;

                if (k == n) {
                    amortizacao = saldo;
                    prestacao = arredondarMoeda(amortizacao.add(juros));
                } else {
                    amortizacao = pmt.subtract(juros);
                    if (amortizacao.compareTo(saldo) > 0) amortizacao = saldo;
                    prestacao = pmt;
                }

                BigDecimal saldoRestante = saldo.subtract(amortizacao).max(BigDecimal.ZERO);
                totalJuros = totalJuros.add(juros);
                totalAmortizacao = totalAmortizacao.add(amortizacao);

                parcelas.add(new ParcelaSimulacaoDTO(
                    k, vencimento, arredondarMoeda(saldo), arredondarMoeda(amortizacao),
                    juros, arredondarMoeda(prestacao), arredondarMoeda(saldoRestante)
                ));
                saldo = saldoRestante;
            }
        } else if (sistemaEfetivo == SistemaAmortizacao.SPV) {
            for (int k = 1; k <= n; k++) {
                LocalDate vencimento = dataBase.plusMonths((long) k + carencia);
                BigDecimal correcao = arredondarMoeda(saldo.multiply(iIdx, MC));
                BigDecimal saldoCorrigido = saldo.add(correcao);
                BigDecimal jurosSpread = arredondarMoeda(saldoCorrigido.multiply(iSpread, MC));
                BigDecimal encargos = arredondarMoeda(correcao.add(jurosSpread));
                BigDecimal amortizacao;
                BigDecimal prestacao;

                if (k == n) {
                    amortizacao = saldo;
                    prestacao = arredondarMoeda(amortizacao.add(encargos));
                } else {
                    int rest = n - k + 1;
                    if (iSpread.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal fator = BigDecimal.ONE.add(iSpread, MC).pow(rest, MC);
                        prestacao = arredondarMoeda(
                            saldoCorrigido.multiply(iSpread.multiply(fator, MC), MC)
                                .divide(fator.subtract(BigDecimal.ONE, MC), MC)
                        );
                    } else {
                        prestacao = arredondarMoeda(saldoCorrigido.divide(BigDecimal.valueOf(rest), MC));
                    }
                    amortizacao = prestacao.subtract(encargos);
                    if (amortizacao.compareTo(BigDecimal.ZERO) < 0) amortizacao = BigDecimal.ZERO;
                    if (amortizacao.compareTo(saldo) > 0) {
                        amortizacao = saldo;
                        prestacao = arredondarMoeda(amortizacao.add(encargos));
                    }
                }

                BigDecimal saldoRestante = saldo.subtract(amortizacao).max(BigDecimal.ZERO);
                totalJuros = totalJuros.add(encargos);
                totalAmortizacao = totalAmortizacao.add(amortizacao);

                parcelas.add(new ParcelaSimulacaoDTO(
                    k, vencimento, arredondarMoeda(saldo), arredondarMoeda(amortizacao),
                    encargos, arredondarMoeda(prestacao), arredondarMoeda(saldoRestante)
                ));
                saldo = saldoRestante;
            }
        } else {
            // SAC_PRE, SAC_POS ou SAC
            BigDecimal amortizacaoConstante = arredondarMoeda(pv.divide(BigDecimal.valueOf(n), MC));
            for (int k = 1; k <= n; k++) {
                LocalDate vencimento = dataBase.plusMonths((long) k + carencia);
                BigDecimal juros = arredondarMoeda(saldo.multiply(iEfetiva, MC));
                BigDecimal amortizacao = (k == n) ? saldo : amortizacaoConstante.min(saldo);
                BigDecimal prestacao = arredondarMoeda(amortizacao.add(juros));
                BigDecimal saldoRestante = saldo.subtract(amortizacao).max(BigDecimal.ZERO);

                totalJuros = totalJuros.add(juros);
                totalAmortizacao = totalAmortizacao.add(amortizacao);

                parcelas.add(new ParcelaSimulacaoDTO(
                    k, vencimento, arredondarMoeda(saldo), arredondarMoeda(amortizacao),
                    juros, prestacao, arredondarMoeda(saldoRestante)
                ));
                saldo = saldoRestante;
            }
        }

        BigDecimal valorTotal = arredondarMoeda(pv.add(totalJuros));
        BigDecimal iofEstimado = arredondarMoeda(pv.multiply(ALIQUOTA_IOF_ESTIMADA, MC));
        BigDecimal seguroEstimado = arredondarMoeda(pv.multiply(ALIQUOTA_SEGURO_ESTIMADA, MC));

        BigDecimal taxaEfetivaMensalPerc = iEfetiva.multiply(CEM, MC).setScale(4, RoundingMode.HALF_UP);
        BigDecimal taxaAnual = BigDecimal.ONE.add(iEfetiva, MC)
            .pow(12, MC)
            .subtract(BigDecimal.ONE, MC)
            .multiply(CEM, MC)
            .setScale(4, RoundingMode.HALF_UP);
        BigDecimal cetAnual = taxaAnual.add(SPREAD_CET_ANUAL).setScale(4, RoundingMode.HALF_UP);
        BigDecimal prestacaoInicial = parcelas.isEmpty() ? BigDecimal.ZERO : parcelas.get(0).prestacao();

        SimulacaoFinanceiraResponseDTO dto = new SimulacaoFinanceiraResponseDTO(
            sistemaEfetivo,
            pv,
            taxaEfetivaMensalPerc,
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

        Map<String, Double> composicao = new LinkedHashMap<>();
        composicao.put("juros", totalJuros.doubleValue());
        composicao.put("iof", iofEstimado.doubleValue());
        composicao.put("seguro", seguroEstimado.doubleValue());
        composicao.put("principal", pv.doubleValue());

        return new SimulacaoDetalhada(
            dto,
            carencia,
            usaIndexador ? indexadorNome : null,
            usaIndexador ? indexadorValor.setScale(2, RoundingMode.HALF_UP) : null,
            usaIndexador ? indexadorPeriodicidade : null,
            composicao
        );
    }

    public BigDecimal arredondarMoeda(BigDecimal valor) {
        if (valor == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    public record SimulacaoDetalhada(
        SimulacaoFinanceiraResponseDTO dto,
        int carenciaMeses,
        String indexadorNome,
        BigDecimal indexadorValor,
        String indexadorPeriodicidade,
        Map<String, Double> composicaoCustos
    ) {}
}
