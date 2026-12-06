package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Faixa de pontuação de risco vinculada a um {@link ParametroCredito}
 * definindo classificação (A, B, C, D) e recomendação sugerida.
 */
@Entity
@Table(name = "faixas_decisao")
public class FaixaDecisao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parametro_id", nullable = false)
    private ParametroCredito parametro;

    @Column(name = "pontuacao_minima", nullable = false, precision = 9, scale = 2)
    private BigDecimal pontuacaoMinima;

    @Column(name = "pontuacao_maxima", nullable = false, precision = 9, scale = 2)
    private BigDecimal pontuacaoMaxima;

    @Column(nullable = false, length = 30)
    private String classificacao;

    @Column(name = "resultado_sugerido", nullable = false, length = 30)
    private String resultadoSugerido;

    public FaixaDecisao() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ParametroCredito getParametro() { return parametro; }
    public void setParametro(ParametroCredito parametro) { this.parametro = parametro; }

    public BigDecimal getPontuacaoMinima() { return pontuacaoMinima; }
    public void setPontuacaoMinima(BigDecimal pontuacaoMinima) { this.pontuacaoMinima = pontuacaoMinima; }

    public BigDecimal getPontuacaoMaxima() { return pontuacaoMaxima; }
    public void setPontuacaoMaxima(BigDecimal pontuacaoMaxima) { this.pontuacaoMaxima = pontuacaoMaxima; }

    public String getClassificacao() { return classificacao; }
    public void setClassificacao(String classificacao) { this.classificacao = classificacao; }

    public String getResultadoSugerido() { return resultadoSugerido; }
    public void setResultadoSugerido(String resultadoSugerido) { this.resultadoSugerido = resultadoSugerido; }
}
