package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO de saída contendo os totais, custos estimados e cronograma completo da simulação financeira.
 */
@Schema(description = "Resultado completo da simulação financeira")
public record SimulacaoFinanceiraResponseDTO(
    SistemaAmortizacao sistemaAmortizacao,
    BigDecimal valorFinanciado,
    BigDecimal taxaJurosMensal,
    BigDecimal taxaAnualEquivalente,
    BigDecimal cetAnualEstimado,
    int prazoMeses,
    BigDecimal prestacaoInicial,
    BigDecimal totalJuros,
    BigDecimal totalAmortizacao,
    BigDecimal valorTotalOperacao,
    BigDecimal iofEstimado,
    BigDecimal seguroEstimado,
    List<ParcelaSimulacaoDTO> parcelas
) {
}
