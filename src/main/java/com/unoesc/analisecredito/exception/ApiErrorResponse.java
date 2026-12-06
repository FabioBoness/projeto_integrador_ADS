package com.unoesc.analisecredito.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Estrutura padronizada de retorno de erros da API REST.
 */
@Schema(description = "Resposta padronizada de erro da API")
public record ApiErrorResponse(
    @Schema(description = "Data e hora da ocorrência do erro")
    LocalDateTime timestamp,

    @Schema(description = "Código HTTP do erro", example = "400")
    int status,

    @Schema(description = "Descrição curta do status HTTP", example = "Bad Request")
    String error,

    @Schema(description = "Mensagem explicativa do erro")
    String message,

    @Schema(description = "Endpoint requisitado", example = "/api/clientes")
    String path,

    @Schema(description = "Lista detalhada de violações de validação (quando aplicável)")
    List<String> details
) {
}
