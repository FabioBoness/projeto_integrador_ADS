package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.domain.enums.ClassificacaoRisco;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de saída com os dados completos da proposta e os indicadores gerados pelo Motor de Análise.
 */
@Schema(description = "Dados completos da proposta de crédito e resultado da análise de risco")
public record PropostaCreditoResponseDTO(
    Long id,
    String numeroProposta,
    Long clienteId,
    String clienteNome,
    String clienteCpfCnpj,
    Long linhaCreditoId,
    String linhaCreditoNome,
    BigDecimal valorSolicitado,
    BigDecimal taxaJurosMensal,
    Integer prazoMeses,
    SistemaAmortizacao sistemaAmortizacao,
    BigDecimal valorGarantia,
    String tipoGarantia,
    String finalidade,
    String observacoes,
    BigDecimal prestacaoInicial,
    BigDecimal totalJuros,
    BigDecimal valorTotalOperacao,
    BigDecimal capacidadePagamento,
    BigDecimal endividamentoProjetado,
    BigDecimal perdaEsperadaEstimada,
    BigDecimal pontuacaoFinal,
    ClassificacaoRisco classificacaoRisco,
    StatusProposta recomendacaoMotor,
    StatusProposta status,
    String parecerTecnico,
    LocalDateTime dataCadastro,
    LocalDateTime dataAtualizacao
) {
    public static PropostaCreditoResponseDTO fromEntity(PropostaCredito entity) {
        return new PropostaCreditoResponseDTO(
            entity.getId(),
            entity.getNumeroProposta(),
            entity.getCliente().getId(),
            entity.getCliente().getNome(),
            entity.getCliente().getCpfCnpj(),
            entity.getLinhaCredito().getId(),
            entity.getLinhaCredito().getNome(),
            entity.getValorSolicitado(),
            entity.getTaxaJurosMensal(),
            entity.getPrazoMeses(),
            entity.getSistemaAmortizacao(),
            entity.getValorGarantia(),
            entity.getTipoGarantia(),
            entity.getFinalidade(),
            entity.getObservacoes(),
            entity.getPrestacaoInicial(),
            entity.getTotalJuros(),
            entity.getValorTotalOperacao(),
            entity.getCapacidadePagamento(),
            entity.getEndividamentoProjetado(),
            entity.getPerdaEsperadaEstimada(),
            entity.getPontuacaoFinal(),
            entity.getClassificacaoRisco(),
            entity.getRecomendacaoMotor(),
            entity.getStatus(),
            entity.getParecerTecnico(),
            entity.getDataCadastro(),
            entity.getDataAtualizacao()
        );
    }
}
