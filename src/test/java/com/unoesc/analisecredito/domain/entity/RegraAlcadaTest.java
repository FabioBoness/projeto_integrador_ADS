package com.unoesc.analisecredito.domain.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes unitários das condições combinadas de {@link RegraAlcada}.
 */
class RegraAlcadaTest {

    @Test
    @DisplayName("Deve validar enquadramento por faixa de valor, risco, endividamento e garantia real")
    void deveValidarEnquadramentoCompletoDeAlcada() {
        RegraAlcada regra = new RegraAlcada();
        regra.setValorMinimo(new BigDecimal("100000.00"));
        regra.setValorMaximo(new BigDecimal("500000.00"));
        regra.setEndividamentoMaximo(new BigDecimal("40.00"));
        regra.setRiscosList(List.of("B", "C"));
        regra.setCoberturaGarantiaMinima(new BigDecimal("100.00"));
        regra.setTiposGarantiaList(List.of("Hipoteca", "Alienação Fiduciária"));
        regra.setNiveisExigidos(3);

        boolean atende = regra.atendeCondicoes(
            new BigDecimal("250000.00"),
            new BigDecimal("32.50"),
            "B - Risco Moderado",
            new BigDecimal("120.00"),
            List.of("Hipoteca")
        );
        assertThat(atende).isTrue();

        boolean foraCobertura = regra.atendeCondicoes(
            new BigDecimal("250000.00"),
            new BigDecimal("32.50"),
            "B - Risco Moderado",
            new BigDecimal("80.00"),
            List.of("Hipoteca")
        );
        assertThat(foraCobertura).isFalse();

        boolean tipoGarantiaDiferente = regra.atendeCondicoes(
            new BigDecimal("250000.00"),
            new BigDecimal("32.50"),
            "B - Risco Moderado",
            new BigDecimal("120.00"),
            List.of("Aval / Fiança")
        );
        assertThat(tipoGarantiaDiferente).isFalse();
    }

    @Test
    @DisplayName("Deve diferenciar garantia real de garantia pessoal (Aval/Fiança)")
    void deveDiferenciarGarantiaRealDePessoal() {
        assertThat(RegraAlcada.ehGarantiaReal("Hipoteca")).isTrue();
        assertThat(RegraAlcada.ehGarantiaReal("Alienação Fiduciária")).isTrue();
        assertThat(RegraAlcada.ehGarantiaReal("Aval / Fiança")).isFalse();
        assertThat(RegraAlcada.ehGarantiaReal("")).isFalse();
    }
}
