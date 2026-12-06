package com.unoesc.analisecredito.domain.entity;

import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidade que representa um cliente proponente (Pessoa Física ou Jurídica)
 * armazenado na tabela {@code clientes} do MySQL.
 */
@Entity
@Table(
    name = "clientes",
    indexes = {
        @Index(name = "idx_clientes_nome", columnList = "nome"),
        @Index(name = "idx_clientes_cpf_cnpj", columnList = "cpf_cnpj")
    }
)
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(name = "cpf_cnpj", nullable = false, unique = true, length = 18)
    private String cpfCnpj;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pessoa", nullable = false, length = 2)
    private TipoPessoa tipoPessoa = TipoPessoa.PF;

    @Column(length = 120)
    private String email;

    @Column(length = 30)
    private String telefone;

    @Column(name = "estado_civil", length = 30)
    private String estadoCivil;

    @Column(name = "renda_mensal", nullable = false, precision = 15, scale = 2)
    private BigDecimal rendaMensal = BigDecimal.ZERO;

    @Column(name = "despesa_mensal", nullable = false, precision = 15, scale = 2)
    private BigDecimal despesaMensal = BigDecimal.ZERO;

    @Column(nullable = false)
    private Integer score = 600;

    @Column(length = 10)
    private String rating = "B";

    @Column(name = "endividamento_atual", nullable = false, precision = 15, scale = 2)
    private BigDecimal endividamentoAtual = BigDecimal.ZERO;

    @Column(name = "patrimonio_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal patrimonioTotal = BigDecimal.ZERO;

    @Column(name = "atividade_remuneratoria", length = 100)
    private String atividadeRemuneratoria;

    @Column(name = "tempo_atividade_meses", nullable = false)
    private Integer tempoAtividadeMeses = 24;

    @Column(name = "movimentacao_media_mensal", precision = 15, scale = 2)
    private BigDecimal movimentacaoMediaMensal = BigDecimal.ZERO;

    @Column(name = "inadimplencia_interna", nullable = false)
    private Boolean inadimplenciaInterna = false;

    @Column(name = "inadimplencia_mercado", nullable = false)
    private Boolean inadimplenciaMercado = false;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    public Cliente() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime agora = LocalDateTime.now();
        this.dataCadastro = agora;
        this.dataAtualizacao = agora;
        if (this.rating == null || this.rating.isBlank()) {
            this.rating = calcularRatingPorScore(this.score);
        }
        if (this.movimentacaoMediaMensal == null) {
            this.movimentacaoMediaMensal = this.rendaMensal != null ? this.rendaMensal : BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.dataAtualizacao = LocalDateTime.now();
        if (this.rating == null || this.rating.isBlank()) {
            this.rating = calcularRatingPorScore(this.score);
        }
    }

    private String calcularRatingPorScore(Integer sc) {
        int s = sc != null ? sc : 600;
        if (s >= 780) return "A";
        if (s >= 650) return "B";
        if (s >= 500) return "C";
        return "D";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCpfCnpj() { return cpfCnpj; }
    public void setCpfCnpj(String cpfCnpj) { this.cpfCnpj = cpfCnpj; }

    public TipoPessoa getTipoPessoa() { return tipoPessoa; }
    public void setTipoPessoa(TipoPessoa tipoPessoa) { this.tipoPessoa = tipoPessoa; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getEstadoCivil() { return estadoCivil; }
    public void setEstadoCivil(String estadoCivil) { this.estadoCivil = estadoCivil; }

    public BigDecimal getRendaMensal() { return rendaMensal; }
    public void setRendaMensal(BigDecimal rendaMensal) { this.rendaMensal = rendaMensal; }

    public BigDecimal getDespesaMensal() { return despesaMensal; }
    public void setDespesaMensal(BigDecimal despesaMensal) { this.despesaMensal = despesaMensal; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public String getRating() { return rating != null ? rating : calcularRatingPorScore(score); }
    public void setRating(String rating) { this.rating = rating; }

    public BigDecimal getEndividamentoAtual() { return endividamentoAtual; }
    public void setEndividamentoAtual(BigDecimal endividamentoAtual) { this.endividamentoAtual = endividamentoAtual; }

    public BigDecimal getPatrimonioTotal() { return patrimonioTotal; }
    public void setPatrimonioTotal(BigDecimal patrimonioTotal) { this.patrimonioTotal = patrimonioTotal; }

    public String getAtividadeRemuneratoria() { return atividadeRemuneratoria; }
    public void setAtividadeRemuneratoria(String atividadeRemuneratoria) { this.atividadeRemuneratoria = atividadeRemuneratoria; }

    public Integer getTempoAtividadeMeses() { return tempoAtividadeMeses; }
    public void setTempoAtividadeMeses(Integer tempoAtividadeMeses) { this.tempoAtividadeMeses = tempoAtividadeMeses; }

    public BigDecimal getMovimentacaoMediaMensal() { return movimentacaoMediaMensal != null ? movimentacaoMediaMensal : BigDecimal.ZERO; }
    public void setMovimentacaoMediaMensal(BigDecimal movimentacaoMediaMensal) { this.movimentacaoMediaMensal = movimentacaoMediaMensal; }

    public Boolean getInadimplenciaInterna() { return inadimplenciaInterna; }
    public void setInadimplenciaInterna(Boolean inadimplenciaInterna) { this.inadimplenciaInterna = inadimplenciaInterna; }

    public Boolean getInadimplenciaMercado() { return inadimplenciaMercado; }
    public void setInadimplenciaMercado(Boolean inadimplenciaMercado) { this.inadimplenciaMercado = inadimplenciaMercado; }

    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }

    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
    public void setDataAtualizacao(LocalDateTime dataAtualizacao) { this.dataAtualizacao = dataAtualizacao; }
}
