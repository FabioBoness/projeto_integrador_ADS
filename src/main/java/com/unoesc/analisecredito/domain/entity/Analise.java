package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Análise técnica detalhada produzida pelo Motor de Decisão de Crédito para uma proposta.
 */
@Entity
@Table(name = "analises")
public class Analise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposta_id", nullable = false, unique = true)
    private PropostaCredito proposta;

    @Column(name = "capacidade_pagamento", precision = 15, scale = 2)
    private BigDecimal capacidadePagamento;

    @Column(precision = 12, scale = 4)
    private BigDecimal liquidez;

    @Column(precision = 12, scale = 4)
    private BigDecimal solvencia;

    @Column(name = "endividamento_projetado", precision = 9, scale = 4)
    private BigDecimal endividamentoProjetado;

    @Column(name = "perda_esperada_estimada", precision = 15, scale = 2)
    private BigDecimal perdaEsperadaEstimada;

    @Column(name = "pontuacao_final", precision = 9, scale = 2)
    private BigDecimal pontuacaoFinal;

    @Column(name = "classificacao_risco", length = 30)
    private String classificacaoRisco;

    @Column(length = 30)
    private String recomendacao;

    @Column(name = "parecer_tecnico", columnDefinition = "TEXT")
    private String parecerTecnico;

    @Column(name = "pontos_fortes", columnDefinition = "TEXT")
    private String pontosFortes;

    @Column(name = "pontos_atencao", columnDefinition = "TEXT")
    private String pontosAtencao;

    @Column(name = "condicoes_recomendadas", columnDefinition = "TEXT")
    private String condicoesRecomendadas;

    @Column(name = "data_analise", nullable = false)
    private LocalDateTime dataAnalise = LocalDateTime.now();

    public Analise() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PropostaCredito getProposta() { return proposta; }
    public void setProposta(PropostaCredito proposta) { this.proposta = proposta; }

    public BigDecimal getCapacidadePagamento() { return capacidadePagamento; }
    public void setCapacidadePagamento(BigDecimal capacidadePagamento) { this.capacidadePagamento = capacidadePagamento; }

    public BigDecimal getLiquidez() { return liquidez; }
    public void setLiquidez(BigDecimal liquidez) { this.liquidez = liquidez; }

    public BigDecimal getSolvencia() { return solvencia; }
    public void setSolvencia(BigDecimal solvencia) { this.solvencia = solvencia; }

    public BigDecimal getEndividamentoProjetado() { return endividamentoProjetado; }
    public void setEndividamentoProjetado(BigDecimal endividamentoProjetado) { this.endividamentoProjetado = endividamentoProjetado; }

    public BigDecimal getPerdaEsperadaEstimada() { return perdaEsperadaEstimada; }
    public void setPerdaEsperadaEstimada(BigDecimal perdaEsperadaEstimada) { this.perdaEsperadaEstimada = perdaEsperadaEstimada; }

    public BigDecimal getPontuacaoFinal() { return pontuacaoFinal; }
    public void setPontuacaoFinal(BigDecimal pontuacaoFinal) { this.pontuacaoFinal = pontuacaoFinal; }

    public String getClassificacaoRisco() { return classificacaoRisco; }
    public void setClassificacaoRisco(String classificacaoRisco) { this.classificacaoRisco = classificacaoRisco; }

    public String getRecomendacao() { return recomendacao; }
    public void setRecomendacao(String recomendacao) { this.recomendacao = recomendacao; }

    public String getParecerTecnico() { return parecerTecnico; }
    public void setParecerTecnico(String parecerTecnico) { this.parecerTecnico = parecerTecnico; }

    public String getPontosFortes() { return pontosFortes; }
    public void setPontosFortes(String pontosFortes) { this.pontosFortes = pontosFortes; }

    public String getPontosAtencao() { return pontosAtencao; }
    public void setPontosAtencao(String pontosAtencao) { this.pontosAtencao = pontosAtencao; }

    public String getCondicoesRecomendadas() { return condicoesRecomendadas; }
    public void setCondicoesRecomendadas(String condicoesRecomendadas) { this.condicoesRecomendadas = condicoesRecomendadas; }

    public LocalDateTime getDataAnalise() { return dataAnalise; }
    public void setDataAnalise(LocalDateTime dataAnalise) { this.dataAnalise = dataAnalise; }
}
