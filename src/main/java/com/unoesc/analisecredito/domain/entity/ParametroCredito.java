package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Parâmetros detalhados de uma Linha de Crédito (taxas, prazos, carência,
 * sistemas de amortização aceitos, indexador de referência e limites).
 */
@Entity
@Table(name = "parametros_credito")
public class ParametroCredito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linha_credito_id", nullable = false)
    private LinhaCredito linhaCredito;

    @Column(name = "taxa_juros_minima", nullable = false, precision = 9, scale = 4)
    private BigDecimal taxaJurosMinima = new BigDecimal("1.5000");

    @Column(name = "taxa_juros_maxima", precision = 9, scale = 4)
    private BigDecimal taxaJurosMaxima;

    @Column(name = "prazo_minimo_meses", nullable = false)
    private Integer prazoMinimoMeses = 1;

    @Column(name = "prazo_maximo_meses", nullable = false)
    private Integer prazoMaximoMeses = 60;

    @Column(name = "carencia_minima_meses", nullable = false)
    private Integer carenciaMinimaMeses = 0;

    @Column(name = "carencia_maxima_meses", nullable = false)
    private Integer carenciaMaximaMeses = 6;

    @Column(name = "sistemas_amortizacao_aceitos", length = 120)
    private String sistemasAmortizacaoAceitos = "SAC_PRE,PRICE";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indexador_id")
    private TaxaMercado indexador;

    @Column(name = "endividamento_maximo", nullable = false, precision = 9, scale = 4)
    private BigDecimal endividamentoMaximo = new BigDecimal("0.3500");

    @Column(name = "cobertura_minima_garantia", nullable = false, precision = 7, scale = 2)
    private BigDecimal coberturaMinimaGarantia = new BigDecimal("100.00");

    @Column(name = "score_minimo", nullable = false)
    private Integer scoreMinimo = 500;

    @Column(name = "rating_minimo", length = 10)
    private String ratingMinimo = "C";

    @Column(name = "valor_minimo_operacao", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorMinimoOperacao = new BigDecimal("1000.00");

    @Column(name = "valor_maximo_operacao", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorMaximoOperacao = new BigDecimal("5000000.00");

    @Column(nullable = false)
    private Boolean ativo = true;

    public ParametroCredito() {
    }

    public List<String> getSistemasList() {
        if (sistemasAmortizacaoAceitos == null || sistemasAmortizacaoAceitos.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(sistemasAmortizacaoAceitos.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
    }

    public void setSistemasList(List<String> sistemas) {
        if (sistemas == null || sistemas.isEmpty()) {
            this.sistemasAmortizacaoAceitos = "";
        } else {
            this.sistemasAmortizacaoAceitos = String.join(",", sistemas);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LinhaCredito getLinhaCredito() { return linhaCredito; }
    public void setLinhaCredito(LinhaCredito linhaCredito) { this.linhaCredito = linhaCredito; }

    public BigDecimal getTaxaJurosMinima() { return taxaJurosMinima; }
    public void setTaxaJurosMinima(BigDecimal taxaJurosMinima) { this.taxaJurosMinima = taxaJurosMinima; }

    public BigDecimal getTaxaJurosMaxima() { return taxaJurosMaxima; }
    public void setTaxaJurosMaxima(BigDecimal taxaJurosMaxima) { this.taxaJurosMaxima = taxaJurosMaxima; }

    public Integer getPrazoMinimoMeses() { return prazoMinimoMeses; }
    public void setPrazoMinimoMeses(Integer prazoMinimoMeses) { this.prazoMinimoMeses = prazoMinimoMeses; }

    public Integer getPrazoMaximoMeses() { return prazoMaximoMeses; }
    public void setPrazoMaximoMeses(Integer prazoMaximoMeses) { this.prazoMaximoMeses = prazoMaximoMeses; }

    public Integer getCarenciaMinimaMeses() { return carenciaMinimaMeses; }
    public void setCarenciaMinimaMeses(Integer carenciaMinimaMeses) { this.carenciaMinimaMeses = carenciaMinimaMeses; }

    public Integer getCarenciaMaximaMeses() { return carenciaMaximaMeses; }
    public void setCarenciaMaximaMeses(Integer carenciaMaximaMeses) { this.carenciaMaximaMeses = carenciaMaximaMeses; }

    public String getSistemasAmortizacaoAceitos() { return sistemasAmortizacaoAceitos; }
    public void setSistemasAmortizacaoAceitos(String sistemasAmortizacaoAceitos) { this.sistemasAmortizacaoAceitos = sistemasAmortizacaoAceitos; }

    public TaxaMercado getIndexador() { return indexador; }
    public void setIndexador(TaxaMercado indexador) { this.indexador = indexador; }

    public BigDecimal getEndividamentoMaximo() { return endividamentoMaximo; }
    public void setEndividamentoMaximo(BigDecimal endividamentoMaximo) { this.endividamentoMaximo = endividamentoMaximo; }

    public BigDecimal getCoberturaMinimaGarantia() { return coberturaMinimaGarantia; }
    public void setCoberturaMinimaGarantia(BigDecimal coberturaMinimaGarantia) { this.coberturaMinimaGarantia = coberturaMinimaGarantia; }

    public Integer getScoreMinimo() { return scoreMinimo; }
    public void setScoreMinimo(Integer scoreMinimo) { this.scoreMinimo = scoreMinimo; }

    public String getRatingMinimo() { return ratingMinimo; }
    public void setRatingMinimo(String ratingMinimo) { this.ratingMinimo = ratingMinimo; }

    public BigDecimal getValorMinimoOperacao() { return valorMinimoOperacao; }
    public void setValorMinimoOperacao(BigDecimal valorMinimoOperacao) { this.valorMinimoOperacao = valorMinimoOperacao; }

    public BigDecimal getValorMaximoOperacao() { return valorMaximoOperacao; }
    public void setValorMaximoOperacao(BigDecimal valorMaximoOperacao) { this.valorMaximoOperacao = valorMaximoOperacao; }

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}
