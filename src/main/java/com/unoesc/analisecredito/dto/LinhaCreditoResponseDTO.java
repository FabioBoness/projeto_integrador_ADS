package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de saída com os parâmetros completos de uma linha de crédito.
 */
@Schema(description = "Dados completos da linha de crédito")
public record LinhaCreditoResponseDTO(
    Long id,
    String nome,
    String categoria,
    String descricao,
    BigDecimal taxaJurosMinima,
    BigDecimal taxaJurosMaxima,
    Integer prazoMinimoMeses,
    Integer prazoMaximoMeses,
    BigDecimal valorMinimoOperacao,
    BigDecimal valorMaximoOperacao,
    Integer scoreMinimo,
    BigDecimal endividamentoMaximoPercentual,
    SistemaAmortizacao sistemaAmortizacaoPadrao,
    Boolean ativa,
    LocalDateTime dataCadastro,
    LocalDateTime dataAtualizacao
) {
    public static LinhaCreditoResponseDTO fromEntity(LinhaCredito entity) {
        return new LinhaCreditoResponseDTO(
            entity.getId(),
            entity.getNome(),
            entity.getCategoria(),
            entity.getDescricao(),
            entity.getTaxaJurosMinima(),
            entity.getTaxaJurosMaxima(),
            entity.getPrazoMinimoMeses(),
            entity.getPrazoMaximoMeses(),
            entity.getValorMinimoOperacao(),
            entity.getValorMaximoOperacao(),
            entity.getScoreMinimo(),
            entity.getEndividamentoMaximoPercentual(),
            entity.getSistemaAmortizacaoPadrao(),
            entity.getAtiva(),
            entity.getDataCadastro(),
            entity.getDataAtualizacao()
        );
    }
}
