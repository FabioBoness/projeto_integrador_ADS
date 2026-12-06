package com.unoesc.analisecredito.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Representa uma parcela individual do cronograma de amortização.
 */
@Schema(description = "Detalhamento de uma parcela do financiamento")
public record ParcelaSimulacaoDTO(
    @Schema(description = "Número sequencial da parcela", example = "1")
    int numero,

    @Schema(description = "Data prevista de vencimento", example = "2026-07-06")
    LocalDate dataVencimento,

    @Schema(description = "Saldo devedor antes do pagamento da parcela", example = "80000.00")
    BigDecimal saldoDevedor,

    @Schema(description = "Parcela de amortização do principal", example = "1589.10")
    BigDecimal amortizacao,

    @Schema(description = "Juros incidentes no período", example = "1480.00")
    BigDecimal juros,

    @Schema(description = "Valor total da prestação (amortização + juros)", example = "3069.10")
    BigDecimal prestacao,

    @Schema(description = "Saldo devedor restante após pagamento", example = "78410.90")
    BigDecimal saldoRestante
) {
}
