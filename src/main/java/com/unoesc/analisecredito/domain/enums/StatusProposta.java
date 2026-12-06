package com.unoesc.analisecredito.domain.enums;

/**
 * Estados possíveis do ciclo de vida de uma proposta de crédito.
 */
public enum StatusProposta {
    EM_ANALISE("Em Análise"),
    APROVADO("Aprovado"),
    APROVADO_COM_RESSALVA("Aprovado com Ressalva"),
    REPROVADO("Reprovado"),
    CANCELADA("Cancelada");

    private final String descricao;

    StatusProposta(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
