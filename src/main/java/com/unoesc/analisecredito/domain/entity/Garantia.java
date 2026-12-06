package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Garantia real ou pessoal vinculada a uma {@link OperacaoCredito}.
 */
@Entity
@Table(name = "garantias")
public class Garantia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operacao_id", nullable = false)
    private OperacaoCredito operacao;

    @Column(name = "tipo_garantia", nullable = false, length = 50)
    private String tipoGarantia;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "valor_garantia", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorGarantia;

    @Column(name = "percentual_cobertura", nullable = false, precision = 7, scale = 2)
    private BigDecimal percentualCobertura;

    public Garantia() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OperacaoCredito getOperacao() { return operacao; }
    public void setOperacao(OperacaoCredito operacao) { this.operacao = operacao; }

    public String getTipoGarantia() { return tipoGarantia; }
    public void setTipoGarantia(String tipoGarantia) { this.tipoGarantia = tipoGarantia; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public BigDecimal getValorGarantia() { return valorGarantia; }
    public void setValorGarantia(BigDecimal valorGarantia) { this.valorGarantia = valorGarantia; }

    public BigDecimal getPercentualCobertura() { return percentualCobertura; }
    public void setPercentualCobertura(BigDecimal percentualCobertura) { this.percentualCobertura = percentualCobertura; }
}
