package com.unoesc.analisecredito.domain.enums;

/**
 * Tipo de personalidade jurídica do cliente proponente.
 */
public enum TipoPessoa {
    PF("Pessoa Física"),
    PJ("Pessoa Jurídica");

    private final String descricao;

    TipoPessoa(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
