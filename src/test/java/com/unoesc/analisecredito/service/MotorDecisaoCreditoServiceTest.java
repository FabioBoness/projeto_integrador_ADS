package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.domain.enums.ClassificacaoRisco;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.dto.ResultadoAnaliseRiscoDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes unitários do {@link MotorDecisaoCreditoService}.
 */
class MotorDecisaoCreditoServiceTest {

    private MotorDecisaoCreditoService motorService;
    private LinhaCredito linhaPadrao;

    @BeforeEach
    void setUp() {
        motorService = new MotorDecisaoCreditoService(new CalculadoraFinanceiraService());
        linhaPadrao = new LinhaCredito();
        linhaPadrao.setNome("Capital de Giro");
        linhaPadrao.setScoreMinimo(550);
        linhaPadrao.setEndividamentoMaximoPercentual(new BigDecimal("35.00"));
    }

    @Test
    @DisplayName("Deve classificar cliente com excelente perfil financeiro como Risco A e recomendar APROVADO")
    void deveAprovarClienteDeBaixoRisco() {
        Cliente cliente = new Cliente();
        cliente.setRendaMensal(new BigDecimal("50000.00"));
        cliente.setDespesaMensal(new BigDecimal("15000.00"));
        cliente.setEndividamentoAtual(new BigDecimal("2000.00"));
        cliente.setScore(850);
        cliente.setTempoAtividadeMeses(60);
        cliente.setInadimplenciaInterna(false);
        cliente.setInadimplenciaMercado(false);

        ResultadoAnaliseRiscoDTO resultado = motorService.avaliar(
            cliente,
            linhaPadrao,
            new BigDecimal("60000.00"),
            new BigDecimal("1.50"),
            36,
            SistemaAmortizacao.PRICE,
            new BigDecimal("90000.00")
        );

        assertThat(resultado.classificacaoRisco()).isEqualTo(ClassificacaoRisco.A);
        assertThat(resultado.recomendacaoMotor()).isEqualTo(StatusProposta.APROVADO);
        assertThat(resultado.pontuacaoFinal()).isGreaterThanOrEqualTo(new BigDecimal("80.00"));
        assertThat(resultado.perdaEsperadaEstimada()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Deve classificar cliente com inadimplência como Risco D e recomendar REPROVADO")
    void deveReprovarClienteInadimplente() {
        Cliente cliente = new Cliente();
        cliente.setRendaMensal(new BigDecimal("15000.00"));
        cliente.setDespesaMensal(new BigDecimal("5000.00"));
        cliente.setEndividamentoAtual(new BigDecimal("1000.00"));
        cliente.setScore(720);
        cliente.setTempoAtividadeMeses(36);
        cliente.setInadimplenciaInterna(true);
        cliente.setInadimplenciaMercado(false);

        ResultadoAnaliseRiscoDTO resultado = motorService.avaliar(
            cliente,
            linhaPadrao,
            new BigDecimal("20000.00"),
            new BigDecimal("1.80"),
            24,
            SistemaAmortizacao.SAC,
            new BigDecimal("25000.00")
        );

        assertThat(resultado.classificacaoRisco()).isEqualTo(ClassificacaoRisco.D);
        assertThat(resultado.recomendacaoMotor()).isEqualTo(StatusProposta.REPROVADO);
        assertThat(resultado.pontuacaoFinal()).isLessThanOrEqualTo(new BigDecimal("35.00"));
        assertThat(resultado.parecerTecnico()).contains("inadimplência interna");
    }
}
