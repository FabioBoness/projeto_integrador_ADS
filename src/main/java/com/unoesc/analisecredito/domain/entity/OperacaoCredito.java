package com.unoesc.analisecredito.domain.entity;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Contrato / Operação de Crédito vinculada a uma {@link PropostaCredito}.
 */
@Entity
@Table(name = "operacoes_credito")
public class OperacaoCredito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_contrato", nullable = false, unique = true, length = 50)
    private String numeroContrato;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linha_credito_id", nullable = false)
    private LinhaCredito linhaCredito;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agencia_id")
    private Agencia agencia;

    @Column(name = "valor_financiado", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorFinanciado;

    @Column(name = "taxa_juros", nullable = false, precision = 9, scale = 6)
    private BigDecimal taxaJuros;

    @Column(name = "prazo_meses", nullable = false)
    private Integer prazoMeses;

    @Column(length = 20)
    private String periodicidade = "Mensal";

    @Enumerated(EnumType.STRING)
    @Column(name = "sistema_amortizacao", nullable = false, length = 20)
    private SistemaAmortizacao sistemaAmortizacao = SistemaAmortizacao.PRICE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indexador_id")
    private TaxaMercado indexador;

    @Column(name = "carencia_meses", nullable = false)
    private Integer carenciaMeses = 0;

    @Column(length = 150)
    private String finalidade;

    @OneToMany(mappedBy = "operacao", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Garantia> garantias = new ArrayList<>();

    public OperacaoCredito() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumeroContrato() { return numeroContrato; }
    public void setNumeroContrato(String numeroContrato) { this.numeroContrato = numeroContrato; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public LinhaCredito getLinhaCredito() { return linhaCredito; }
    public void setLinhaCredito(LinhaCredito linhaCredito) { this.linhaCredito = linhaCredito; }

    public Agencia getAgencia() { return agencia; }
    public void setAgencia(Agencia agencia) { this.agencia = agencia; }

    public BigDecimal getValorFinanciado() { return valorFinanciado; }
    public void setValorFinanciado(BigDecimal valorFinanciado) { this.valorFinanciado = valorFinanciado; }

    public BigDecimal getTaxaJuros() { return taxaJuros; }
    public void setTaxaJuros(BigDecimal taxaJuros) { this.taxaJuros = taxaJuros; }

    public Integer getPrazoMeses() { return prazoMeses; }
    public void setPrazoMeses(Integer prazoMeses) { this.prazoMeses = prazoMeses; }

    public String getPeriodicidade() { return periodicidade; }
    public void setPeriodicidade(String periodicidade) { this.periodicidade = periodicidade; }

    public SistemaAmortizacao getSistemaAmortizacao() { return sistemaAmortizacao; }
    public void setSistemaAmortizacao(SistemaAmortizacao sistemaAmortizacao) { this.sistemaAmortizacao = sistemaAmortizacao; }

    public TaxaMercado getIndexador() { return indexador; }
    public void setIndexador(TaxaMercado indexador) { this.indexador = indexador; }

    public Integer getCarenciaMeses() { return carenciaMeses != null ? carenciaMeses : 0; }
    public void setCarenciaMeses(Integer carenciaMeses) { this.carenciaMeses = carenciaMeses; }

    public String getFinalidade() { return finalidade; }
    public void setFinalidade(String finalidade) { this.finalidade = finalidade; }

    public List<Garantia> getGarantias() { return garantias; }
    public void setGarantias(List<Garantia> garantias) { this.garantias = garantias; }
}
