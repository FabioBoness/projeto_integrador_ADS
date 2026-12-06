package com.unoesc.analisecredito.domain.entity;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Entidade que representa um usuário do sistema, seu perfil, permissões por módulo,
 * nível de alçada autorizado (1 a 4) e agências vinculadas.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 200)
    private String passwordHash;

    @Column(name = "first_name", length = 80)
    private String firstName;

    @Column(name = "last_name", length = 80)
    private String lastName;

    @Column(length = 120)
    private String email;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "is_superuser", nullable = false)
    private Boolean superuser = false;

    @Column(length = 80)
    private String cargo = "Analista de Crédito";

    @Column(length = 80)
    private String setor = "Crédito";

    @Column(length = 30)
    private String telefone;

    @Column(name = "nivel_votacao_autorizado", nullable = false)
    private Integer nivelVotacaoAutorizado = 1;

    @Column(name = "pode_cadastrar_proposta", nullable = false)
    private Boolean podeCadastrarProposta = true;

    @Column(name = "pode_analisar_proposta", nullable = false)
    private Boolean podeAnalisarProposta = true;

    @Column(name = "pode_consultar_historico", nullable = false)
    private Boolean podeConsultarHistorico = true;

    @Column(name = "pode_gerenciar_parametros", nullable = false)
    private Boolean podeGerenciarParametros = false;

    @Column(name = "pode_gerenciar_instituicao", nullable = false)
    private Boolean podeGerenciarInstituicao = false;

    @Column(name = "pode_gerenciar_usuarios", nullable = false)
    private Boolean podeGerenciarUsuarios = false;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "usuario_agencias",
        joinColumns = @JoinColumn(name = "usuario_id"),
        inverseJoinColumns = @JoinColumn(name = "agencia_id")
    )
    private Set<Agencia> agencias = new HashSet<>();

    public Usuario() {
    }

    public String getFullName() {
        String f = firstName != null ? firstName.trim() : "";
        String l = lastName != null ? lastName.trim() : "";
        String full = (f + " " + l).trim();
        return full.isEmpty() ? username : full;
    }

    public String getIniciais() {
        if (firstName != null && !firstName.isBlank()) {
            String p1 = firstName.trim().substring(0, 1).toUpperCase();
            String p2 = (lastName != null && !lastName.isBlank())
                ? lastName.trim().substring(0, 1).toUpperCase()
                : (firstName.trim().length() > 1 ? firstName.trim().substring(1, 2).toUpperCase() : "");
            return p1 + p2;
        }
        return username != null && username.length() >= 2
            ? username.substring(0, 2).toUpperCase()
            : "US";
    }

    public boolean temVisaoGeral() {
        return Boolean.TRUE.equals(superuser)
            || Boolean.TRUE.equals(podeGerenciarInstituicao)
            || Boolean.TRUE.equals(podeGerenciarUsuarios);
    }

    public boolean possuiPermissao(String modulo) {
        if (Boolean.TRUE.equals(superuser)) {
            return true;
        }
        return switch (modulo) {
            case "pode_cadastrar_proposta" -> Boolean.TRUE.equals(podeCadastrarProposta);
            case "pode_analisar_proposta" -> Boolean.TRUE.equals(podeAnalisarProposta);
            case "pode_consultar_historico" -> Boolean.TRUE.equals(podeConsultarHistorico);
            case "pode_gerenciar_parametros" -> Boolean.TRUE.equals(podeGerenciarParametros);
            case "pode_gerenciar_instituicao" -> Boolean.TRUE.equals(podeGerenciarInstituicao);
            case "pode_gerenciar_usuarios" -> Boolean.TRUE.equals(podeGerenciarUsuarios);
            default -> false;
        };
    }

    public boolean temAgencia(Long agenciaId) {
        if (agenciaId == null || agencias == null) return false;
        return agencias.stream().anyMatch(a -> agenciaId.equals(a.getId()));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public Boolean getSuperuser() { return superuser; }
    public void setSuperuser(Boolean superuser) { this.superuser = superuser; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getSetor() { return setor; }
    public void setSetor(String setor) { this.setor = setor; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public Integer getNivelVotacaoAutorizado() { return nivelVotacaoAutorizado; }
    public void setNivelVotacaoAutorizado(Integer nivelVotacaoAutorizado) { this.nivelVotacaoAutorizado = nivelVotacaoAutorizado; }

    public Boolean getPodeCadastrarProposta() { return podeCadastrarProposta; }
    public void setPodeCadastrarProposta(Boolean podeCadastrarProposta) { this.podeCadastrarProposta = podeCadastrarProposta; }

    public Boolean getPodeAnalisarProposta() { return podeAnalisarProposta; }
    public void setPodeAnalisarProposta(Boolean podeAnalisarProposta) { this.podeAnalisarProposta = podeAnalisarProposta; }

    public Boolean getPodeConsultarHistorico() { return podeConsultarHistorico; }
    public void setPodeConsultarHistorico(Boolean podeConsultarHistorico) { this.podeConsultarHistorico = podeConsultarHistorico; }

    public Boolean getPodeGerenciarParametros() { return podeGerenciarParametros; }
    public void setPodeGerenciarParametros(Boolean podeGerenciarParametros) { this.podeGerenciarParametros = podeGerenciarParametros; }

    public Boolean getPodeGerenciarInstituicao() { return podeGerenciarInstituicao; }
    public void setPodeGerenciarInstituicao(Boolean podeGerenciarInstituicao) { this.podeGerenciarInstituicao = podeGerenciarInstituicao; }

    public Boolean getPodeGerenciarUsuarios() { return podeGerenciarUsuarios; }
    public void setPodeGerenciarUsuarios(Boolean podeGerenciarUsuarios) { this.podeGerenciarUsuarios = podeGerenciarUsuarios; }

    public Set<Agencia> getAgencias() { return agencias; }
    public void setAgencias(Set<Agencia> agencias) { this.agencias = agencias; }
}
