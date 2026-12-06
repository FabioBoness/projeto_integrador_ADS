package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.StatusProposta;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * DTO para atualização deliberativa de status de uma proposta de crédito.
 */
@Schema(description = "Requisição para atualização do status de uma proposta")
public record AtualizarStatusPropostaDTO(
    @NotNull(message = "O novo status da proposta é obrigatório")
    @Schema(description = "Novo status da proposta", example = "APROVADO")
    StatusProposta status,

    @Schema(description = "Justificativa ou parecer do analista responsável pela decisão", example = "Proposta aprovada em comitê após verificação das garantias.")
    String parecerAnalista
) {
}
