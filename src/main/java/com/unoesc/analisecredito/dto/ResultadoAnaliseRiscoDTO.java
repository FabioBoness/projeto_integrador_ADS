package com.unoesc.analisecredito.dto;

import com.unoesc.analisecredito.domain.enums.ClassificacaoRisco;
import com.unoesc.analisecredito.domain.enums.StatusProposta;

import java.math.BigDecimal;

/**
 * Resultado consolidado da execução do Motor de Decisão de Crédito.
 */
public record ResultadoAnaliseRiscoDTO(
    BigDecimal prestacaoInicial,
    BigDecimal totalJuros,
    BigDecimal valorTotalOperacao,
    BigDecimal capacidadePagamento,
    BigDecimal endividamentoProjetado,
    BigDecimal perdaEsperadaEstimada,
    BigDecimal pontuacaoFinal,
    ClassificacaoRisco classificacaoRisco,
    StatusProposta recomendacaoMotor,
    String parecerTecnico
) {
}
