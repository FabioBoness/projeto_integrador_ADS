package com.unoesc.analisecredito.domain.enums;

/**
 * Faixas de classificação de risco calculadas pelo Motor de Decisão de Crédito.
 */
public enum ClassificacaoRisco {
    A("Risco Baixo"),
    B("Risco Moderado"),
    C("Risco Alto"),
    D("Risco Crítico");

    private final String descricao;

    ClassificacaoRisco(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
