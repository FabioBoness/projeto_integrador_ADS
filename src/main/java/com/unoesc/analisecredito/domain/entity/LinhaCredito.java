package com.unoesc.analisecredito.domain.entity;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidade que representa uma linha de crédito e seus parâmetros operacionais
 * (limites de valor, prazo, taxa de juros e critérios mínimos de aprovação).
 */
@Entity
@Table(name = "linhas_credito")
public class LinhaCredito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nome;

    @Column(nullable = false, length = 50)
    private String categoria = "Empresarial";

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "taxa_juros_minima", nullable = false, precision = 7, scale = 4)
    private BigDecimal taxaJurosMinima = new BigDecimal("1.5000");

    @Column(name = "taxa_juros_maxima", nullable = false, precision = 7, scale = 4)
    private BigDecimal taxaJurosMaxima = new BigDecimal("4.5000");

    @Column(name = "prazo_minimo_meses", nullable = false)
    private Integer prazoMinimoMeses = 1;

    @Column(name = "prazo_maximo_meses", nullable = false)
    private Integer prazoMaximoMeses = 60;

    @Column(name = "valor_minimo_operacao", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorMinimoOperacao = new BigDecimal("1000.00");

    @Column(name = "valor_maximo_operacao", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorMaximoOperacao = new BigDecimal("1000000.00");

    @Column(name = "score_minimo", nullable = false)
    private Integer scoreMinimo = 500;

    @Column(name = "endividamento_maximo_percentual", nullable = false, precision = 5, scale = 2)
    private BigDecimal endividamentoMaximoPercentual = new BigDecimal("35.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "sistema_amortizacao_padrao", nullable = false, length = 10)
    private SistemaAmortizacao sistemaAmortizacaoPadrao = SistemaAmortizacao.PRICE;

    @Column(nullable = false)
    private Boolean ativa = true;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    public LinhaCredito() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime agora = LocalDateTime.now();
        this.dataCadastro = agora;
        this.dataAtualizacao = agora;
    }

    @PreUpdate
    protected void onUpdate() {
        this.dataAtualizacao = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BigDecimal getTaxaJurosMinima() {
        return taxaJurosMinima;
    }

    public void setTaxaJurosMinima(BigDecimal taxaJurosMinima) {
        this.taxaJurosMinima = taxaJurosMinima;
    }

    public BigDecimal getTaxaJurosMaxima() {
        return taxaJurosMaxima;
    }

    public void setTaxaJurosMaxima(BigDecimal taxaJurosMaxima) {
        this.taxaJurosMaxima = taxaJurosMaxima;
    }

    public Integer getPrazoMinimoMeses() {
        return prazoMinimoMeses;
    }

    public void setPrazoMinimoMeses(Integer prazoMinimoMeses) {
        this.prazoMinimoMeses = prazoMinimoMeses;
    }

    public Integer getPrazoMaximoMeses() {
        return prazoMaximoMeses;
    }

    public void setPrazoMaximoMeses(Integer prazoMaximoMeses) {
        this.prazoMaximoMeses = prazoMaximoMeses;
    }

    public BigDecimal getValorMinimoOperacao() {
        return valorMinimoOperacao;
    }

    public void setValorMinimoOperacao(BigDecimal valorMinimoOperacao) {
        this.valorMinimoOperacao = valorMinimoOperacao;
    }

    public BigDecimal getValorMaximoOperacao() {
        return valorMaximoOperacao;
    }

    public void setValorMaximoOperacao(BigDecimal valorMaximoOperacao) {
        this.valorMaximoOperacao = valorMaximoOperacao;
    }

    public Integer getScoreMinimo() {
        return scoreMinimo;
    }

    public void setScoreMinimo(Integer scoreMinimo) {
        this.scoreMinimo = scoreMinimo;
    }

    public BigDecimal getEndividamentoMaximoPercentual() {
        return endividamentoMaximoPercentual;
    }

    public void setEndividamentoMaximoPercentual(BigDecimal endividamentoMaximoPercentual) {
        this.endividamentoMaximoPercentual = endividamentoMaximoPercentual;
    }

    public SistemaAmortizacao getSistemaAmortizacaoPadrao() {
        return sistemaAmortizacaoPadrao;
    }

    public void setSistemaAmortizacaoPadrao(SistemaAmortizacao sistemaAmortizacaoPadrao) {
        this.sistemaAmortizacaoPadrao = sistemaAmortizacaoPadrao;
    }

    public Boolean getAtiva() {
        return ativa;
    }

    public void setAtiva(Boolean ativa) {
        this.ativa = ativa;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDateTime dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public LocalDateTime getDataAtualizacao() {
        return dataAtualizacao;
    }

    public void setDataAtualizacao(LocalDateTime dataAtualizacao) {
        this.dataAtualizacao = dataAtualizacao;
    }
}
