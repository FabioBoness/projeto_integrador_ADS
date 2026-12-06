package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * DTO de entrada para criação e atualização de propostas de crédito.
 */
@Schema(description = "Dados de entrada para abertura ou atualização de proposta de crédito")
public record PropostaCreditoRequestDTO(
    @NotNull(message = "O ID do cliente é obrigatório")
    @Schema(description = "Identificador do cliente proponente", example = "1")
    Long clienteId,

    @NotNull(message = "O ID da linha de crédito é obrigatório")
    @Schema(description = "Identificador da linha de crédito escolhida", example = "1")
    Long linhaCreditoId,

    @NotNull(message = "O valor solicitado é obrigatório")
    @DecimalMin(value = "100.00", message = "O valor solicitado deve ser de pelo menos R$ 100,00")
    @Schema(description = "Valor financiado solicitado (R$)", example = "80000.00")
    BigDecimal valorSolicitado,

    @NotNull(message = "A taxa de juros mensal é obrigatória")
    @DecimalMin(value = "0.01", message = "A taxa de juros mensal deve ser maior que zero")
    @DecimalMax(value = "30.00", message = "A taxa de juros mensal não pode ultrapassar 30% a.m.")
    @Schema(description = "Taxa de juros contratada (% ao mês)", example = "1.85")
    BigDecimal taxaJurosMensal,

    @NotNull(message = "O prazo em meses é obrigatório")
    @Min(value = 1, message = "O prazo deve ser de pelo menos 1 mês")
    @Max(value = 420, message = "O prazo máximo permitido é de 420 meses")
    @Schema(description = "Prazo da operação em meses", example = "36")
    Integer prazoMeses,

    @Schema(description = "Sistema de amortização (PRICE ou SAC). Se omitido, usa o padrão da linha.", example = "PRICE")
    SistemaAmortizacao sistemaAmortizacao,

    @DecimalMin(value = "0.00", message = "O valor da garantia não pode ser negativo")
    @Schema(description = "Valor estimado da garantia oferecida (R$)", example = "100000.00")
    BigDecimal valorGarantia,

    @Size(max = 80, message = "O tipo de garantia deve ter no máximo 80 caracteres")
    @Schema(description = "Tipo de garantia (ex.: Alienação Fiduciária, Hipoteca, Aval)", example = "Alienação Fiduciária")
    String tipoGarantia,

    @Size(max = 200, message = "A finalidade deve ter no máximo 200 caracteres")
    @Schema(description = "Finalidade do crédito solicitado", example = "Aquisição de maquinário industrial")
    String finalidade,

    @Schema(description = "Observações adicionais sobre a proposta", example = "Cliente com bom histórico de movimentação.")
    String observacoes
) {
}
