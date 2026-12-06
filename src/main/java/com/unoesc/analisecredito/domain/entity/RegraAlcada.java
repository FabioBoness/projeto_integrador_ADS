package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * Regra de alçada de votação (Níveis 1 a 4) parametrizada por linha de crédito,
 * considerando faixa de valor, endividamento projetado, risco do proponente,
 * cobertura de garantia real e tipos de garantia.
 */
@Entity
@Table(name = "regras_alcada")
public class RegraAlcada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linha_credito_id", nullable = false)
    private LinhaCredito linhaCredito;

    @Column(length = 150)
    private String descricao = "";

    @Column(name = "valor_minimo", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorMinimo = BigDecimal.ZERO;

    @Column(name = "valor_maximo", precision = 15, scale = 2)
    private BigDecimal valorMaximo;

    @Column(length = 10)
    private String rating;

    @Column(name = "endividamento_minimo", precision = 6, scale = 2)
    private BigDecimal endividamentoMinimo;

    @Column(name = "endividamento_maximo", precision = 6, scale = 2)
    private BigDecimal endividamentoMaximo;

    @Column(name = "riscos_proponente", length = 80)
    private String riscosProponente = "";

    @Column(name = "cobertura_garantia_minima", precision = 7, scale = 2)
    private BigDecimal coberturaGarantiaMinima;

    @Column(name = "cobertura_garantia_maxima", precision = 7, scale = 2)
    private BigDecimal coberturaGarantiaMaxima;

    @Column(name = "tipos_garantia", length = 250)
    private String tiposGarantia = "";

    @Column(name = "niveis_exigidos", nullable = false)
    private Integer niveisExigidos = 1;

    @Column(nullable = false)
    private Boolean ativo = true;

    public RegraAlcada() {
    }

    public static boolean ehGarantiaReal(String tipoGarantia) {
        if (tipoGarantia == null || tipoGarantia.isBlank()) {
            return false;
        }
        String norm = tipoGarantia.trim().toLowerCase(Locale.ROOT);
        if (norm.contains("aval") || norm.contains("fiança") || norm.contains("fianca")) {
            return false;
        }
        return true;
    }

    public static String normalizarTipoGarantia(String tipoGarantia) {
        String norm = tipoGarantia == null ? "" : tipoGarantia.trim().toLowerCase(Locale.ROOT);
        if (norm.isEmpty()) return "SEM_GARANTIA";
        if (norm.contains("aval") || norm.contains("fiança") || norm.contains("fianca")) return "aval / fiança";
        if (norm.contains("aliena")) return "alienação fiduciária";
        if (norm.contains("hipoteca")) return "hipoteca";
        if (norm.contains("penhor")) return "penhor agrícola";
        if (norm.contains("aplica") || norm.contains("cess")) return "aplicação financeira";
        return norm;
    }

    public List<String> getRiscosList() {
        List<String> list = new ArrayList<>();
        if (riscosProponente != null && !riscosProponente.isBlank()) {
            for (String s : riscosProponente.split(",")) {
                if (!s.isBlank()) list.add(s.trim().toUpperCase(Locale.ROOT));
            }
        }
        if (rating != null && !rating.isBlank() && !list.contains(rating.trim().toUpperCase(Locale.ROOT))) {
            list.add(rating.trim().toUpperCase(Locale.ROOT));
        }
        return list;
    }

    public void setRiscosList(List<String> list) {
        this.riscosProponente = (list == null || list.isEmpty()) ? "" : String.join(",", list);
    }

    public List<String> getTiposGarantiaList() {
        List<String> list = new ArrayList<>();
        if (tiposGarantia != null && !tiposGarantia.isBlank()) {
            for (String s : tiposGarantia.split("\\|")) {
                if (!s.isBlank()) list.add(s.trim());
            }
        }
        return list;
    }

    public void setTiposGarantiaList(List<String> list) {
        this.tiposGarantia = (list == null || list.isEmpty()) ? "" : String.join("|", list);
    }

    public boolean atendeCondicoes(
            BigDecimal valor,
            BigDecimal endividamentoProjetado,
            String riscoProponente,
            BigDecimal coberturaGarantiaReal,
            List<String> tiposGarantiaOperacao) {

        if (valorMinimo != null && valor.compareTo(valorMinimo) < 0) return false;
        if (valorMaximo != null && valor.compareTo(valorMaximo) > 0) return false;

        if (endividamentoMinimo != null) {
            if (endividamentoProjetado == null || endividamentoProjetado.compareTo(endividamentoMinimo) < 0) return false;
        }
        if (endividamentoMaximo != null) {
            if (endividamentoProjetado == null || endividamentoProjetado.compareTo(endividamentoMaximo) > 0) return false;
        }

        List<String> riscosRegra = getRiscosList();
        if (!riscosRegra.isEmpty()) {
            String riscoNorm = (riscoProponente != null && !riscoProponente.isBlank())
                ? riscoProponente.trim().substring(0, 1).toUpperCase(Locale.ROOT)
                : "";
            if (riscoNorm.isEmpty() || !riscosRegra.contains(riscoNorm)) return false;
        }

        if (coberturaGarantiaMinima != null) {
            if (coberturaGarantiaReal == null || coberturaGarantiaReal.compareTo(coberturaGarantiaMinima) < 0) return false;
        }
        if (coberturaGarantiaMaxima != null) {
            if (coberturaGarantiaReal == null || coberturaGarantiaReal.compareTo(coberturaGarantiaMaxima) > 0) return false;
        }

        List<String> tiposRegra = getTiposGarantiaList();
        if (!tiposRegra.isEmpty()) {
            Set<String> tiposRegraNorm = new HashSet<>();
            for (String t : tiposRegra) {
                tiposRegraNorm.add("SEM_GARANTIA".equals(t) ? "SEM_GARANTIA" : normalizarTipoGarantia(t));
            }
            Set<String> tiposOpNorm = new HashSet<>();
            if (tiposGarantiaOperacao == null || tiposGarantiaOperacao.isEmpty()) {
                tiposOpNorm.add("SEM_GARANTIA");
            } else {
                for (String t : tiposGarantiaOperacao) {
                    tiposOpNorm.add(normalizarTipoGarantia(t));
                }
            }
            tiposOpNorm.retainAll(tiposRegraNorm);
            if (tiposOpNorm.isEmpty()) return false;
        }

        return true;
    }

    public String getNivelBadgeLabel() {
        return switch (niveisExigidos != null ? niveisExigidos : 1) {
            case 1 -> "Nível 1";
            case 2 -> "Níveis 1 e 2";
            case 3 -> "Níveis 1, 2 e 3";
            case 4 -> "Níveis 1, 2, 3 e 4";
            default -> "Nível " + niveisExigidos;
        };
    }

    public String getAprovadorFinal() {
        return switch (niveisExigidos != null ? niveisExigidos : 1) {
            case 1 -> "Analista de Crédito";
            case 2 -> "Gestor de Alçada / Gerente";
            case 3 -> "Comitê Regional / Superintendente";
            case 4 -> "Diretoria Executiva / Conselho";
            default -> "-";
        };
    }

    public String getRiscosDisplay() {
        Map<String, String> map = Map.of(
            "A", "A - Risco Baixo",
            "B", "B - Risco Moderado",
            "C", "C - Risco Alto",
            "D", "D - Risco Crítico"
        );
        List<String> list = getRiscosList();
        if (list.isEmpty()) return "";
        return String.join(", ", list.stream().map(r -> map.getOrDefault(r, r)).toList());
    }

    public String getTiposGarantiaDisplay() {
        Map<String, String> map = Map.of(
            "SEM_GARANTIA", "Sem Garantia",
            "Aval / Fiança", "Aval / Fiança Solidária",
            "Alienação Fiduciária", "Alienação Fiduciária (Real)",
            "Hipoteca", "Hipoteca Imobiliária (Real)",
            "Penhor agrícola", "Penhor Agrícola / Mercantil (Real)",
            "Aplicação Financeira", "Aplicação Financeira / Cessão (Real)"
        );
        List<String> list = getTiposGarantiaList();
        if (list.isEmpty()) return "";
        return String.join(", ", list.stream().map(t -> map.getOrDefault(t, t)).toList());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LinhaCredito getLinhaCredito() { return linhaCredito; }
    public void setLinhaCredito(LinhaCredito linhaCredito) { this.linhaCredito = linhaCredito; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public BigDecimal getValorMinimo() { return valorMinimo; }
    public void setValorMinimo(BigDecimal valorMinimo) { this.valorMinimo = valorMinimo; }

    public BigDecimal getValorMaximo() { return valorMaximo; }
    public void setValorMaximo(BigDecimal valorMaximo) { this.valorMaximo = valorMaximo; }

    public String getRating() { return rating; }
    public void setRating(String rating) { this.rating = rating; }

    public BigDecimal getEndividamentoMinimo() { return endividamentoMinimo; }
    public void setEndividamentoMinimo(BigDecimal endividamentoMinimo) { this.endividamentoMinimo = endividamentoMinimo; }

    public BigDecimal getEndividamentoMaximo() { return endividamentoMaximo; }
    public void setEndividamentoMaximo(BigDecimal endividamentoMaximo) { this.endividamentoMaximo = endividamentoMaximo; }

    public String getRiscosProponente() { return riscosProponente; }
    public void setRiscosProponente(String riscosProponente) { this.riscosProponente = riscosProponente; }

    public BigDecimal getCoberturaGarantiaMinima() { return coberturaGarantiaMinima; }
    public void setCoberturaGarantiaMinima(BigDecimal coberturaGarantiaMinima) { this.coberturaGarantiaMinima = coberturaGarantiaMinima; }

    public BigDecimal getCoberturaGarantiaMaxima() { return coberturaGarantiaMaxima; }
    public void setCoberturaGarantiaMaxima(BigDecimal coberturaGarantiaMaxima) { this.coberturaGarantiaMaxima = coberturaGarantiaMaxima; }

    public String getTiposGarantia() { return tiposGarantia; }
    public void setTiposGarantia(String tiposGarantia) { this.tiposGarantia = tiposGarantia; }

    public Integer getNiveisExigidos() { return niveisExigidos; }
    public void setNiveisExigidos(Integer niveisExigidos) { this.niveisExigidos = niveisExigidos; }

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}
