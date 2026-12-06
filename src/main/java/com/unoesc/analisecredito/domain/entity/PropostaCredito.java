package com.unoesc.analisecredito.domain.entity;

import com.unoesc.analisecredito.domain.enums.ClassificacaoRisco;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidade principal que representa uma proposta de crédito vinculada a um
 * {@link Cliente}, {@link LinhaCredito} e {@link OperacaoCredito}, armazenando
 * também os indicadores calculados pelo Motor de Decisão de Crédito.
 */
@Entity
@Table(
    name = "propostas_credito",
    indexes = {
        @Index(name = "idx_propostas_numero", columnList = "numero_proposta"),
        @Index(name = "idx_propostas_status", columnList = "status"),
        @Index(name = "idx_propostas_cliente", columnList = "cliente_id")
    }
)
public class PropostaCredito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_proposta", nullable = false, unique = true, length = 40)
    private String numeroProposta;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "operacao_id")
    private OperacaoCredito operacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linha_credito_id", nullable = false)
    private LinhaCredito linhaCredito;

    @Column(name = "valor_solicitado", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorSolicitado;

    @Column(name = "valor_aprovado", precision = 15, scale = 2)
    private BigDecimal valorAprovado;

    @Column(name = "taxa_juros_mensal", nullable = false, precision = 7, scale = 4)
    private BigDecimal taxaJurosMensal;

    @Column(name = "prazo_meses", nullable = false)
    private Integer prazoMeses;

    @Enumerated(EnumType.STRING)
    @Column(name = "sistema_amortizacao", nullable = false, length = 20)
    private SistemaAmortizacao sistemaAmortizacao = SistemaAmortizacao.PRICE;

    @Column(name = "valor_garantia", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorGarantia = BigDecimal.ZERO;

    @Column(name = "tipo_garantia", length = 80)
    private String tipoGarantia;

    @Column(length = 200)
    private String finalidade;

    @Column(name = "parecer_proponente", columnDefinition = "TEXT")
    private String parecerProponente;

    @Column(columnDefinition = "TEXT")
    private String observacoes;

    // Resultados financeiros e de risco calculados automaticamente pelo motor
    @Column(name = "prestacao_inicial", precision = 15, scale = 2)
    private BigDecimal prestacaoInicial;

    @Column(name = "total_juros", precision = 15, scale = 2)
    private BigDecimal totalJuros;

    @Column(name = "valor_total_operacao", precision = 15, scale = 2)
    private BigDecimal valorTotalOperacao;

    @Column(name = "capacidade_pagamento", precision = 15, scale = 2)
    private BigDecimal capacidadePagamento;

    @Column(name = "endividamento_projetado", precision = 7, scale = 2)
    private BigDecimal endividamentoProjetado;

    @Column(name = "perda_esperada_estimada", precision = 15, scale = 2)
    private BigDecimal perdaEsperadaEstimada;

    @Column(name = "pontuacao_final", precision = 6, scale = 2)
    private BigDecimal pontuacaoFinal;

    @Column(name = "nivel_votacao_exigido")
    private Integer nivelVotacaoExigido = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "classificacao_risco", length = 5)
    private ClassificacaoRisco classificacaoRisco;

    @Enumerated(EnumType.STRING)
    @Column(name = "recomendacao_motor", length = 30)
    private StatusProposta recomendacaoMotor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusProposta status = StatusProposta.EM_ANALISE;

    @Column(name = "parecer_tecnico", columnDefinition = "TEXT")
    private String parecerTecnico;

    @Column(name = "data_conclusao")
    private LocalDateTime dataConclusao;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    public PropostaCredito() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime agora = LocalDateTime.now();
        this.dataCadastro = agora;
        this.dataAtualizacao = agora;
        if (this.nivelVotacaoExigido == null) {
            this.nivelVotacaoExigido = 1;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.dataAtualizacao = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumeroProposta() { return numeroProposta; }
    public void setNumeroProposta(String numeroProposta) { this.numeroProposta = numeroProposta; }

    public OperacaoCredito getOperacao() { return operacao; }
    public void setOperacao(OperacaoCredito operacao) { this.operacao = operacao; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public LinhaCredito getLinhaCredito() { return linhaCredito; }
    public void setLinhaCredito(LinhaCredito linhaCredito) { this.linhaCredito = linhaCredito; }

    public BigDecimal getValorSolicitado() { return valorSolicitado; }
    public void setValorSolicitado(BigDecimal valorSolicitado) { this.valorSolicitado = valorSolicitado; }

    public BigDecimal getValorAprovado() { return valorAprovado; }
    public void setValorAprovado(BigDecimal valorAprovado) { this.valorAprovado = valorAprovado; }

    public BigDecimal getTaxaJurosMensal() { return taxaJurosMensal; }
    public void setTaxaJurosMensal(BigDecimal taxaJurosMensal) { this.taxaJurosMensal = taxaJurosMensal; }

    public Integer getPrazoMeses() { return prazoMeses; }
    public void setPrazoMeses(Integer prazoMeses) { this.prazoMeses = prazoMeses; }

    public SistemaAmortizacao getSistemaAmortizacao() { return sistemaAmortizacao; }
    public void setSistemaAmortizacao(SistemaAmortizacao sistemaAmortizacao) { this.sistemaAmortizacao = sistemaAmortizacao; }

    public BigDecimal getValorGarantia() { return valorGarantia; }
    public void setValorGarantia(BigDecimal valorGarantia) { this.valorGarantia = valorGarantia; }

    public String getTipoGarantia() { return tipoGarantia; }
    public void setTipoGarantia(String tipoGarantia) { this.tipoGarantia = tipoGarantia; }

    public String getFinalidade() { return finalidade; }
    public void setFinalidade(String finalidade) { this.finalidade = finalidade; }

    public String getParecerProponente() { return parecerProponente; }
    public void setParecerProponente(String parecerProponente) { this.parecerProponente = parecerProponente; }

    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public BigDecimal getPrestacaoInicial() { return prestacaoInicial; }
    public void setPrestacaoInicial(BigDecimal prestacaoInicial) { this.prestacaoInicial = prestacaoInicial; }

    public BigDecimal getTotalJuros() { return totalJuros; }
    public void setTotalJuros(BigDecimal totalJuros) { this.totalJuros = totalJuros; }

    public BigDecimal getValorTotalOperacao() { return valorTotalOperacao; }
    public void setValorTotalOperacao(BigDecimal valorTotalOperacao) { this.valorTotalOperacao = valorTotalOperacao; }

    public BigDecimal getCapacidadePagamento() { return capacidadePagamento; }
    public void setCapacidadePagamento(BigDecimal capacidadePagamento) { this.capacidadePagamento = capacidadePagamento; }

    public BigDecimal getEndividamentoProjetado() { return endividamentoProjetado; }
    public void setEndividamentoProjetado(BigDecimal endividamentoProjetado) { this.endividamentoProjetado = endividamentoProjetado; }

    public BigDecimal getPerdaEsperadaEstimada() { return perdaEsperadaEstimada; }
    public void setPerdaEsperadaEstimada(BigDecimal perdaEsperadaEstimada) { this.perdaEsperadaEstimada = perdaEsperadaEstimada; }

    public BigDecimal getPontuacaoFinal() { return pontuacaoFinal; }
    public void setPontuacaoFinal(BigDecimal pontuacaoFinal) { this.pontuacaoFinal = pontuacaoFinal; }

    public Integer getNivelVotacaoExigido() { return nivelVotacaoExigido != null ? nivelVotacaoExigido : 1; }
    public void setNivelVotacaoExigido(Integer nivelVotacaoExigido) { this.nivelVotacaoExigido = nivelVotacaoExigido; }

    public ClassificacaoRisco getClassificacaoRisco() { return classificacaoRisco; }
    public void setClassificacaoRisco(ClassificacaoRisco classificacaoRisco) { this.classificacaoRisco = classificacaoRisco; }

    public StatusProposta getRecomendacaoMotor() { return recomendacaoMotor; }
    public void setRecomendacaoMotor(StatusProposta recomendacaoMotor) { this.recomendacaoMotor = recomendacaoMotor; }

    public StatusProposta getStatus() { return status; }
    public void setStatus(StatusProposta status) { this.status = status; }

    public String getParecerTecnico() { return parecerTecnico; }
    public void setParecerTecnico(String parecerTecnico) { this.parecerTecnico = parecerTecnico; }

    public LocalDateTime getDataConclusao() { return dataConclusao; }
    public void setDataConclusao(LocalDateTime dataConclusao) { this.dataConclusao = dataConclusao; }

    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }

    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
    public void setDataAtualizacao(LocalDateTime dataAtualizacao) { this.dataAtualizacao = dataAtualizacao; }
}
