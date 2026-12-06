package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

/**
 * Regra de exigência documental (Obrigatório/Opcional) vinculando {@link LinhaCredito} e {@link TipoDocumento}.
 */
@Entity
@Table(
    name = "regras_documentacao_linha",
    uniqueConstraints = @UniqueConstraint(columnNames = {"linha_credito_id", "tipo_documento_id"})
)
public class RegraDocumentacaoLinha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linha_credito_id", nullable = false)
    private LinhaCredito linhaCredito;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_documento_id", nullable = false)
    private TipoDocumento tipoDocumento;

    @Column(nullable = false, length = 20)
    private String obrigatoriedade = "OBRIGATORIO";

    @Column(name = "validade_recomendada", length = 60)
    private String validadeRecomendada = "";

    public RegraDocumentacaoLinha() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LinhaCredito getLinhaCredito() { return linhaCredito; }
    public void setLinhaCredito(LinhaCredito linhaCredito) { this.linhaCredito = linhaCredito; }

    public TipoDocumento getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(TipoDocumento tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getObrigatoriedade() { return obrigatoriedade; }
    public void setObrigatoriedade(String obrigatoriedade) { this.obrigatoriedade = obrigatoriedade; }

    public String getValidadeRecomendada() { return validadeRecomendada; }
    public void setValidadeRecomendada(String validadeRecomendada) { this.validadeRecomendada = validadeRecomendada; }
}
