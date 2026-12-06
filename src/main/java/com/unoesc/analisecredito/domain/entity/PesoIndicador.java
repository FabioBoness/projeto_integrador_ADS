package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Peso e sentido de um indicador de risco configurado para um {@link ParametroCredito}.
 */
@Entity
@Table(
    name = "pesos_indicadores",
    uniqueConstraints = @UniqueConstraint(columnNames = {"parametro_id", "indicador"})
)
public class PesoIndicador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parametro_id", nullable = false)
    private ParametroCredito parametro;

    @Column(nullable = false, length = 50)
    private String indicador;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal peso = new BigDecimal("0.2000");

    @Column(nullable = false, length = 20)
    private String sentido = "POSITIVO";

    @Column(nullable = false)
    private Boolean ativo = true;

    public PesoIndicador() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ParametroCredito getParametro() { return parametro; }
    public void setParametro(ParametroCredito parametro) { this.parametro = parametro; }

    public String getIndicador() { return indicador; }
    public void setIndicador(String indicador) { this.indicador = indicador; }

    public BigDecimal getPeso() { return peso; }
    public void setPeso(BigDecimal peso) { this.peso = peso; }

    public String getSentido() { return sentido; }
    public void setSentido(String sentido) { this.sentido = sentido; }

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}
