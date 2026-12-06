package com.unoesc.analisecredito.domain.enums;

import java.util.Set;

/**
 * Sistemas de amortização financeira suportados pelo motor de simulação.
 */
public enum SistemaAmortizacao {
    SAC_PRE("SAC Pré-fixado"),
    SAC_POS("SAC Pós-fixado"),
    PRICE("Price (Parcelas Fixas)"),
    SPV("SPV (Sistema de Pagamento Variável)"),
    SAC("Sistema SAC (Amortização Constante)");

    public static final Set<SistemaAmortizacao> EXIGEM_INDEXADOR = Set.of(SAC_POS, SPV);

    private final String descricao;

    SistemaAmortizacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean exigeIndexador() {
        return EXIGEM_INDEXADOR.contains(this);
    }

    public static SistemaAmortizacao fromCode(String code) {
        if (code == null || code.isBlank()) {
            return PRICE;
        }
        try {
            return SistemaAmortizacao.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return PRICE;
        }
    }
}
