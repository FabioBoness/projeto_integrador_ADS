package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Documento vinculado ao checklist e anexos de uma {@link PropostaCredito}.
 */
@Entity
@Table(name = "documentos_proposta")
public class DocumentoProposta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposta_id", nullable = false)
    private PropostaCredito proposta;

    @Column(name = "tipo_documento", nullable = false, length = 120)
    private String tipoDocumento;

    @Column(name = "nome_arquivo", length = 255)
    private String nomeArquivo;

    @Column(name = "content_type", length = 120)
    private String contentType;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "conteudo_arquivo", length = 16777215)
    private byte[] conteudoArquivo;

    @Column(nullable = false, length = 20)
    private String status = "EMITIDO";

    @Column(nullable = false)
    private Boolean obrigatorio = true;

    @Column(name = "data_envio", nullable = false)
    private LocalDateTime dataEnvio = LocalDateTime.now();

    @Column(columnDefinition = "TEXT")
    private String observacao;

    public DocumentoProposta() {
    }

    public boolean isPossuiArquivo() {
        return nomeArquivo != null && !nomeArquivo.isBlank();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PropostaCredito getProposta() { return proposta; }
    public void setProposta(PropostaCredito proposta) { this.proposta = proposta; }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNomeArquivo() { return nomeArquivo; }
    public void setNomeArquivo(String nomeArquivo) { this.nomeArquivo = nomeArquivo; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public byte[] getConteudoArquivo() { return conteudoArquivo; }
    public void setConteudoArquivo(byte[] conteudoArquivo) { this.conteudoArquivo = conteudoArquivo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Boolean getObrigatorio() { return obrigatorio; }
    public void setObrigatorio(Boolean obrigatorio) { this.obrigatorio = obrigatorio; }

    public LocalDateTime getDataEnvio() { return dataEnvio; }
    public void setDataEnvio(LocalDateTime dataEnvio) { this.dataEnvio = dataEnvio; }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
}
