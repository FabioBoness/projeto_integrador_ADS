package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * DTO de entrada para criação e atualização de clientes proponentes.
 */
@Schema(description = "Dados de entrada para cadastro ou atualização de cliente")
public record ClienteRequestDTO(
    @NotBlank(message = "O nome é obrigatório")
    @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
    @Schema(description = "Nome completo ou razão social", example = "Metalúrgica Oeste Ltda")
    String nome,

    @NotBlank(message = "O CPF/CNPJ é obrigatório")
    @Size(max = 18, message = "O CPF/CNPJ deve ter no máximo 18 caracteres")
    @Schema(description = "CPF ou CNPJ único do proponente", example = "12.345.678/0001-90")
    String cpfCnpj,

    @NotNull(message = "O tipo de pessoa é obrigatório")
    @Schema(description = "Tipo de pessoa (PF ou PJ)", example = "PJ")
    TipoPessoa tipoPessoa,

    @Email(message = "Informe um e-mail válido")
    @Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres")
    @Schema(description = "Endereço de e-mail para contato", example = "financeiro@metalurgicaoeste.com.br")
    String email,

    @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres")
    @Schema(description = "Telefone de contato", example = "(49) 99988-7766")
    String telefone,

    @NotNull(message = "A renda mensal é obrigatória")
    @DecimalMin(value = "0.00", message = "A renda mensal não pode ser negativa")
    @Schema(description = "Renda ou receita bruta mensal (R$)", example = "45000.00")
    BigDecimal rendaMensal,

    @NotNull(message = "A despesa mensal é obrigatória")
    @DecimalMin(value = "0.00", message = "A despesa mensal não pode ser negativa")
    @Schema(description = "Despesa operacional ou pessoal mensal (R$)", example = "18000.00")
    BigDecimal despesaMensal,

    @NotNull(message = "O score de crédito é obrigatório")
    @Min(value = 0, message = "O score mínimo permitido é 0")
    @Max(value = 1000, message = "O score máximo permitido é 1000")
    @Schema(description = "Score de crédito (0 a 1000)", example = "780")
    Integer score,

    @NotNull(message = "O endividamento atual é obrigatório")
    @DecimalMin(value = "0.00", message = "O endividamento atual não pode ser negativo")
    @Schema(description = "Comprometimento mensal atual com outras dívidas (R$)", example = "3500.00")
    BigDecimal endividamentoAtual,

    @NotNull(message = "O patrimônio total é obrigatório")
    @DecimalMin(value = "0.00", message = "O patrimônio total não pode ser negativo")
    @Schema(description = "Patrimônio líquido/total declarado (R$)", example = "650000.00")
    BigDecimal patrimonioTotal,

    @NotNull(message = "O tempo de atividade é obrigatório")
    @Min(value = 0, message = "O tempo de atividade não pode ser negativo")
    @Schema(description = "Tempo de atividade ou relacionamento em meses", example = "48")
    Integer tempoAtividadeMeses,

    @Schema(description = "Indica se possui restrição ou inadimplência interna", example = "false")
    Boolean inadimplenciaInterna,

    @Schema(description = "Indica se possui restrição em birôs de crédito (SCR/Serasa)", example = "false")
    Boolean inadimplenciaMercado
) {
}
