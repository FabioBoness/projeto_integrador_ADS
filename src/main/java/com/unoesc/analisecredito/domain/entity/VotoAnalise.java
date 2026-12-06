package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Registro de voto de um usuário em uma alçada (Nível 1 a 4) na regra Melhor de 3.
 */
@Entity
@Table(
    name = "votos_analise",
    uniqueConstraints = @UniqueConstraint(columnNames = {"proposta_id", "nivel_votacao", "usuario_id"}),
    indexes = @Index(name = "idx_votos_proposta_nivel", columnList = "proposta_id, nivel_votacao")
)
public class VotoAnalise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposta_id", nullable = false)
    private PropostaCredito proposta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "nivel_votacao", nullable = false)
    private Integer nivelVotacao;

    @Column(nullable = false, length = 30)
    private String voto;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String parecer;

    @Column(name = "data_voto", nullable = false)
    private LocalDateTime dataVoto = LocalDateTime.now();

    public VotoAnalise() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PropostaCredito getProposta() { return proposta; }
    public void setProposta(PropostaCredito proposta) { this.proposta = proposta; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public Integer getNivelVotacao() { return nivelVotacao; }
    public void setNivelVotacao(Integer nivelVotacao) { this.nivelVotacao = nivelVotacao; }

    public String getVoto() { return voto; }
    public void setVoto(String voto) { this.voto = voto; }

    public String getParecer() { return parecer; }
    public void setParecer(String parecer) { this.parecer = parecer; }

    public LocalDateTime getDataVoto() { return dataVoto; }
    public void setDataVoto(LocalDateTime dataVoto) { this.dataVoto = dataVoto; }
}
