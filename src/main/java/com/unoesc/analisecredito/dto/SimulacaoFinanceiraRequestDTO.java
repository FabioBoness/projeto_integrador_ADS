package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * DTO de entrada para simulação financeira avulsa (Price ou SAC).
 */
@Schema(description = "Parâmetros de entrada para simulação de financiamento")
public record SimulacaoFinanceiraRequestDTO(
    @NotNull(message = "O valor financiado é obrigatório")
    @DecimalMin(value = "100.00", message = "O valor financiado deve ser de pelo menos R$ 100,00")
    @Schema(description = "Valor principal a financiar (R$)", example = "50000.00")
    BigDecimal valorFinanciado,

    @NotNull(message = "A taxa de juros mensal é obrigatória")
    @DecimalMin(value = "0.01", message = "A taxa de juros mensal deve ser maior que zero")
    @DecimalMax(value = "30.00", message = "A taxa de juros mensal não pode ultrapassar 30% a.m.")
    @Schema(description = "Taxa de juros mensal (% a.m.)", example = "1.50")
    BigDecimal taxaJurosMensal,

    @NotNull(message = "O prazo em meses é obrigatório")
    @Min(value = 1, message = "O prazo deve ser de pelo menos 1 mês")
    @Max(value = 420, message = "O prazo máximo permitido é de 420 meses")
    @Schema(description = "Prazo do financiamento em meses", example = "24")
    Integer prazoMeses,

    @NotNull(message = "O sistema de amortização é obrigatório")
    @Schema(description = "Sistema de amortização (PRICE ou SAC)", example = "PRICE")
    SistemaAmortizacao sistemaAmortizacao
) {
}
