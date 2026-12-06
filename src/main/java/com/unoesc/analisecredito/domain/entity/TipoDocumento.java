package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

/**
 * Catálogo de tipos de documentos exigíveis nas propostas de crédito.
 */
@Entity
@Table(name = "tipos_documento")
public class TipoDocumento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String nome;

    @Column(nullable = false, length = 50)
    private String categoria = "Cadastral";

    @Column(name = "validade_recomendada", length = 60)
    private String validadeRecomendada = "";

    @Column(nullable = false)
    private Boolean ativo = true;

    public TipoDocumento() {
    }

    public TipoDocumento(String nome, String categoria, String validadeRecomendada) {
        this.nome = nome;
        this.categoria = categoria;
        this.validadeRecomendada = validadeRecomendada;
        this.ativo = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getValidadeRecomendada() { return validadeRecomendada; }
    public void setValidadeRecomendada(String validadeRecomendada) { this.validadeRecomendada = validadeRecomendada; }

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}
