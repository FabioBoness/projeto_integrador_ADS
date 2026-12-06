package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.dto.SimulacaoFinanceiraResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes unitários da {@link CalculadoraFinanceiraService}.
 */
class CalculadoraFinanceiraServiceTest {

    private CalculadoraFinanceiraService calculadora;

    @BeforeEach
    void setUp() {
        calculadora = new CalculadoraFinanceiraService();
    }

    @Test
    @DisplayName("Deve calcular corretamente o financiamento pela Tabela Price quitando todo o saldo")
    void deveCalcularTabelaPriceCorretamente() {
        SimulacaoFinanceiraResponseDTO resultado = calculadora.simular(
            new BigDecimal("10000.00"),
            new BigDecimal("2.00"),
            12,
            SistemaAmortizacao.PRICE
        );

        assertThat(resultado.parcelas()).hasSize(12);
        assertThat(resultado.totalAmortizacao()).isEqualByComparingTo("10000.00");
        assertThat(resultado.parcelas().get(11).saldoRestante()).isEqualByComparingTo("0.00");
        assertThat(resultado.prestacaoInicial()).isEqualByComparingTo("945.60");
        assertThat(resultado.totalJuros()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Deve calcular corretamente o Sistema SAC com parcelas decrescentes e menos juros que Price")
    void deveCalcularSistemaSacComMenosJurosQuePrice() {
        SimulacaoFinanceiraResponseDTO sac = calculadora.simular(
            new BigDecimal("24000.00"),
            new BigDecimal("1.50"),
            24,
            SistemaAmortizacao.SAC
        );
        SimulacaoFinanceiraResponseDTO price = calculadora.simular(
            new BigDecimal("24000.00"),
            new BigDecimal("1.50"),
            24,
            SistemaAmortizacao.PRICE
        );

        assertThat(sac.parcelas()).hasSize(24);
        assertThat(sac.parcelas().get(0).prestacao()).isGreaterThan(sac.parcelas().get(23).prestacao());
        assertThat(sac.totalAmortizacao()).isEqualByComparingTo("24000.00");
        assertThat(sac.totalJuros()).isLessThan(price.totalJuros());
    }
}
