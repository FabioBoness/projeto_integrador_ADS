package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * DTO de entrada para criação e atualização de linhas de crédito.
 */
@Schema(description = "Dados de entrada para cadastro ou atualização de linha de crédito")
public record LinhaCreditoRequestDTO(
    @NotBlank(message = "O nome da linha de crédito é obrigatório")
    @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
    @Schema(description = "Nome único da linha de crédito", example = "Capital de Giro Empresarial")
    String nome,

    @NotBlank(message = "A categoria é obrigatória")
    @Size(max = 50, message = "A categoria deve ter no máximo 50 caracteres")
    @Schema(description = "Categoria da linha (Empresarial, Pessoal, Agronegócio, Imobiliário)", example = "Empresarial")
    String categoria,

    @Schema(description = "Descrição detalhada da finalidade da linha", example = "Crédito destinado ao financiamento de fluxo de caixa e estoque.")
    String descricao,

    @NotNull(message = "A taxa de juros mínima é obrigatória")
    @DecimalMin(value = "0.01", message = "A taxa de juros mínima deve ser maior que zero")
    @Schema(description = "Taxa de juros mínima permitida (% ao mês)", example = "1.45")
    BigDecimal taxaJurosMinima,

    @NotNull(message = "A taxa de juros máxima é obrigatória")
    @DecimalMin(value = "0.01", message = "A taxa de juros máxima deve ser maior que zero")
    @Schema(description = "Taxa de juros máxima permitida (% ao mês)", example = "3.90")
    BigDecimal taxaJurosMaxima,

    @NotNull(message = "O prazo mínimo é obrigatório")
    @Min(value = 1, message = "O prazo mínimo deve ser de pelo menos 1 mês")
    @Schema(description = "Prazo mínimo em meses", example = "6")
    Integer prazoMinimoMeses,

    @NotNull(message = "O prazo máximo é obrigatório")
    @Min(value = 1, message = "O prazo máximo deve ser de pelo menos 1 mês")
    @Schema(description = "Prazo máximo em meses", example = "60")
    Integer prazoMaximoMeses,

    @NotNull(message = "O valor mínimo da operação é obrigatório")
    @DecimalMin(value = "100.00", message = "O valor mínimo deve ser maior ou igual a R$ 100,00")
    @Schema(description = "Valor mínimo financiável (R$)", example = "5000.00")
    BigDecimal valorMinimoOperacao,

    @NotNull(message = "O valor máximo da operação é obrigatório")
    @DecimalMin(value = "100.00", message = "O valor máximo deve ser maior ou igual a R$ 100,00")
    @Schema(description = "Valor máximo financiável (R$)", example = "500000.00")
    BigDecimal valorMaximoOperacao,

    @NotNull(message = "O score mínimo é obrigatório")
    @Min(value = 0, message = "O score mínimo deve estar entre 0 e 1000")
    @Max(value = 1000, message = "O score mínimo deve estar entre 0 e 1000")
    @Schema(description = "Score mínimo recomendado para a linha", example = "550")
    Integer scoreMinimo,

    @NotNull(message = "O limite de endividamento máximo é obrigatório")
    @DecimalMin(value = "5.00", message = "O limite de endividamento deve ser de no mínimo 5%")
    @DecimalMax(value = "100.00", message = "O limite de endividamento não pode ultrapassar 100%")
    @Schema(description = "Percentual máximo de comprometimento da renda (%)", example = "35.00")
    BigDecimal endividamentoMaximoPercentual,

    @NotNull(message = "O sistema de amortização padrão é obrigatório")
    @Schema(description = "Sistema de amortização padrão (PRICE ou SAC)", example = "PRICE")
    SistemaAmortizacao sistemaAmortizacaoPadrao,

    @Schema(description = "Indica se a linha está ativa para novas propostas", example = "true")
    Boolean ativa
) {
}
