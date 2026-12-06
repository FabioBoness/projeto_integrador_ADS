package com.unoesc.analisecredito.domain.enums;

/**
 * Sistemas de amortização financeira suportados pelo motor de simulação.
 */
public enum SistemaAmortizacao {
    PRICE("Tabela Price (Parcelas Fixas)"),
    SAC("Sistema SAC (Amortização Constante)");

    private final String descricao;

    SistemaAmortizacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
