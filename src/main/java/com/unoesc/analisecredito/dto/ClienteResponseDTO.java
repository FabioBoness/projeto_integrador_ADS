package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de saída com os dados completos de um cliente cadastrado.
 */
@Schema(description = "Dados completos do cliente proponente")
public record ClienteResponseDTO(
    Long id,
    String nome,
    String cpfCnpj,
    TipoPessoa tipoPessoa,
    String email,
    String telefone,
    BigDecimal rendaMensal,
    BigDecimal despesaMensal,
    Integer score,
    BigDecimal endividamentoAtual,
    BigDecimal patrimonioTotal,
    Integer tempoAtividadeMeses,
    Boolean inadimplenciaInterna,
    Boolean inadimplenciaMercado,
    LocalDateTime dataCadastro,
    LocalDateTime dataAtualizacao
) {
    public static ClienteResponseDTO fromEntity(Cliente entity) {
        return new ClienteResponseDTO(
            entity.getId(),
            entity.getNome(),
            entity.getCpfCnpj(),
            entity.getTipoPessoa(),
            entity.getEmail(),
            entity.getTelefone(),
            entity.getRendaMensal(),
            entity.getDespesaMensal(),
            entity.getScore(),
            entity.getEndividamentoAtual(),
            entity.getPatrimonioTotal(),
            entity.getTempoAtividadeMeses(),
            entity.getInadimplenciaInterna(),
            entity.getInadimplenciaMercado(),
            entity.getDataCadastro(),
            entity.getDataAtualizacao()
        );
    }
}
