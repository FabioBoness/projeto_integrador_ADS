package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidade que representa taxas e índices de mercado (CDI, Selic, IPCA, TR, TJLP).
 */
@Entity
@Table(name = "taxas_mercado")
public class TaxaMercado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String nome;

    @Column(nullable = false, length = 50)
    private String tipo = "Taxa de Juros";

    @Column(nullable = false, length = 80)
    private String fonte = "Banco Central do Brasil";

    @Column(name = "valor_atual", nullable = false, precision = 9, scale = 4)
    private BigDecimal valorAtual;

    @Column(nullable = false, length = 20)
    private String periodicidade = "a.a.";

    @Column(name = "data_atualizacao")
    private LocalDate dataAtualizacao = LocalDate.now();

    @Column(nullable = false)
    private Boolean ativo = true;

    public TaxaMercado() {
    }

    @PrePersist
    @PreUpdate
    protected void touchDate() {
        this.dataAtualizacao = LocalDate.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getFonte() { return fonte; }
    public void setFonte(String fonte) { this.fonte = fonte; }

    public BigDecimal getValorAtual() { return valorAtual; }
    public void setValorAtual(BigDecimal valorAtual) { this.valorAtual = valorAtual; }

    public String getPeriodicidade() { return periodicidade; }
    public void setPeriodicidade(String periodicidade) { this.periodicidade = periodicidade; }

    public LocalDate getDataAtualizacao() { return dataAtualizacao; }
    public void setDataAtualizacao(LocalDate dataAtualizacao) { this.dataAtualizacao = dataAtualizacao; }

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}
