package com.unoesc.analisecredito.controller.web;

import com.unoesc.analisecredito.config.AuthInterceptor;
import com.unoesc.analisecredito.domain.entity.Agencia;
import com.unoesc.analisecredito.domain.entity.Usuario;
import com.unoesc.analisecredito.repository.AgenciaRepository;
import com.unoesc.analisecredito.repository.UsuarioRepository;
import com.unoesc.analisecredito.service.FormatUtils;
import com.unoesc.analisecredito.service.PasswordService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

/**
 * Controlador web do módulo Configurações: Agências ({@code /instituicao}) e Usuários ({@code /usuarios}).
 */
@Controller
public class ConfiguracoesWebController {

    private static final List<String> UFS = List.of(
        "AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG",
        "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO"
    );

    private final AgenciaRepository agenciaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordService passwordService;

    public ConfiguracoesWebController(
            AgenciaRepository agenciaRepository,
            UsuarioRepository usuarioRepository,
            PasswordService passwordService) {
        this.agenciaRepository = agenciaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordService = passwordService;
    }

    @GetMapping({"/configuracoes", "/configuracoes/"})
    public String configuracoesHub(HttpServletRequest request, RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (user.possuiPermissao("pode_gerenciar_usuarios")) return "redirect:/usuarios";
        if (user.possuiPermissao("pode_gerenciar_instituicao")) return "redirect:/instituicao";
        ra.addFlashAttribute("msgError", "Acesso não autorizado ao módulo de Configurações.");
        return "redirect:/";
    }

    @GetMapping({"/instituicao", "/instituicao/", "/configuracoes/agencias", "/configuracoes/agencias/"})
    public String agenciasView(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(name = "agencia_id", required = false) Long agenciaId,
            HttpServletRequest request,
            Model model,
            RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_gerenciar_instituicao")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado ao gerenciamento de Agências.");
            return "redirect:/";
        }

        String termo = q.trim().toLowerCase(Locale.ROOT);
        List<Agencia> agencias = agenciaRepository.findAllByOrderByCodigoAsc().stream()
            .filter(a -> {
                if (!termo.isEmpty()) {
                    boolean match = (a.getCodigo() != null && a.getCodigo().toLowerCase(Locale.ROOT).contains(termo))
                        || (a.getNome() != null && a.getNome().toLowerCase(Locale.ROOT).contains(termo))
                        || (a.getCidade() != null && a.getCidade().toLowerCase(Locale.ROOT).contains(termo))
                        || (a.getUf() != null && a.getUf().toLowerCase(Locale.ROOT).contains(termo));
                    if (!match) return false;
                }
                if ("ativa".equals(status) && !Boolean.TRUE.equals(a.getAtiva())) return false;
                if ("inativa".equals(status) && Boolean.TRUE.equals(a.getAtiva())) return false;
                return true;
            })
            .toList();

        Agencia selecionada = agenciaId != null
            ? agenciaRepository.findById(agenciaId).orElse(agencias.isEmpty() ? null : agencias.get(0))
            : (agencias.isEmpty() ? null : agencias.get(0));

        model.addAttribute("agencias", agencias);
        model.addAttribute("agenciaSelecionada", selecionada);
        model.addAttribute("totalAgencias", agenciaRepository.count());
        model.addAttribute("totalAtivas", agenciaRepository.countByAtivaTrue());
        model.addAttribute("totalInativas", agenciaRepository.countByAtivaFalse());
        model.addAttribute("q", q);
        model.addAttribute("statusFilter", status);
        model.addAttribute("ufs", UFS);
        return "instituicao/instituicao";
    }

    @PostMapping({"/instituicao/agencias/salvar", "/instituicao/agencias/salvar/"})
    @Transactional
    public String salvarAgencia(HttpServletRequest request, RedirectAttributes ra) {
        String idStr = param(request, "agencia_id");
        String codigo = param(request, "codigo");
        String nome = param(request, "nome");
        String cidade = param(request, "cidade");
        String uf = param(request, "uf").toUpperCase(Locale.ROOT);

        if (codigo.isEmpty() || nome.isEmpty()) {
            ra.addFlashAttribute("msgError", "Código e Nome da Agência são obrigatórios.");
            return "redirect:/instituicao";
        }

        Agencia agencia;
        if (!idStr.isEmpty()) {
            Long id = Long.parseLong(idStr);
            agencia = agenciaRepository.findById(id).orElseThrow();
            if (agenciaRepository.existsByCodigoAndIdNot(codigo, id)) {
                ra.addFlashAttribute("msgError", "Já existe outra agência cadastrada com o código '" + codigo + "'.");
                return "redirect:/instituicao?agencia_id=" + id;
            }
            agencia.setCodigo(codigo);
            agencia.setNome(nome);
            agencia.setCidade(cidade);
            agencia.setUf(uf);
            agencia = agenciaRepository.save(agencia);
            ra.addFlashAttribute("msgSuccess", "Agência '" + agencia.getCodigo() + " - " + agencia.getNome() + "' atualizada com sucesso!");
        } else {
            if (agenciaRepository.existsByCodigo(codigo)) {
                ra.addFlashAttribute("msgError", "Já existe uma agência cadastrada com o código '" + codigo + "'.");
                return "redirect:/instituicao";
            }
            agencia = agenciaRepository.save(new Agencia(codigo, nome, cidade, uf));
            ra.addFlashAttribute("msgSuccess", "Agência '" + agencia.getCodigo() + " - " + agencia.getNome() + "' cadastrada com sucesso!");
        }
        return "redirect:/instituicao?agencia_id=" + agencia.getId();
    }

    @GetMapping({"/instituicao/agencias/{id}/status", "/instituicao/agencias/{id}/status/"})
    @Transactional
    public String alternarStatusAgencia(@PathVariable Long id, RedirectAttributes ra) {
        Agencia a = agenciaRepository.findById(id).orElse(null);
        if (a != null) {
            a.setAtiva(!Boolean.TRUE.equals(a.getAtiva()));
            agenciaRepository.save(a);
            ra.addFlashAttribute("msgSuccess", "Agência '" + a.getCodigo() + " - " + a.getNome() + "' " + (a.getAtiva() ? "ativada" : "inativada") + " com sucesso.");
        }
        return "redirect:/instituicao?agencia_id=" + id;
    }

    @GetMapping({"/usuarios", "/usuarios/"})
    public String usuariosView(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String cargo,
            @RequestParam(defaultValue = "") String setor,
            @RequestParam(defaultValue = "") String alcada,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(name = "user_id", required = false) Long userId,
            HttpServletRequest request,
            Model model,
            RedirectAttributes ra) {
        Usuario current = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!current.possuiPermissao("pode_gerenciar_usuarios")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado à Gestão de Usuários.");
            return "redirect:/";
        }

        List<Usuario> todos = usuarioRepository.findAllByOrderByFirstNameAscUsernameAsc();
        String termo = q.trim().toLowerCase(Locale.ROOT);
        Integer alcadaInt = FormatUtils.parseInt(alcada, null);

        List<Usuario> filtrados = todos.stream().filter(u -> {
            if (!termo.isEmpty()) {
                boolean match = u.getUsername().toLowerCase(Locale.ROOT).contains(termo)
                    || u.getFullName().toLowerCase(Locale.ROOT).contains(termo)
                    || (u.getEmail() != null && u.getEmail().toLowerCase(Locale.ROOT).contains(termo));
                if (!match) return false;
            }
            if (!cargo.isBlank() && (u.getCargo() == null || !u.getCargo().equalsIgnoreCase(cargo))) return false;
            if (!setor.isBlank() && (u.getSetor() == null || !u.getSetor().equalsIgnoreCase(setor))) return false;
            if (alcadaInt != null && !alcadaInt.equals(u.getNivelVotacaoAutorizado())) return false;
            if ("ativo".equals(status) && !Boolean.TRUE.equals(u.getActive())) return false;
            if ("inativo".equals(status) && Boolean.TRUE.equals(u.getActive())) return false;
            return true;
        }).toList();

        List<String> cargosDisponiveis = todos.stream().map(Usuario::getCargo).filter(c -> c != null && !c.isBlank()).distinct().sorted().toList();
        List<String> setoresDisponiveis = todos.stream().map(Usuario::getSetor).filter(s -> s != null && !s.isBlank()).distinct().sorted().toList();

        Usuario selecionado = userId != null
            ? usuarioRepository.findWithAgenciasById(userId).orElse(filtrados.isEmpty() ? null : filtrados.get(0))
            : (filtrados.isEmpty() ? null : filtrados.get(0));

        model.addAttribute("usuarios", filtrados);
        model.addAttribute("usuarioSelecionado", selecionado);
        model.addAttribute("agencias", agenciaRepository.findByAtivaTrueOrderByCodigoAsc());
        model.addAttribute("totalUsuarios", usuarioRepository.count());
        model.addAttribute("totalAtivos", usuarioRepository.countByActiveTrue());
        model.addAttribute("totalInativos", usuarioRepository.countByActiveFalse());
        model.addAttribute("q", q);
        model.addAttribute("cargoFilter", cargo);
        model.addAttribute("setorFilter", setor);
        model.addAttribute("alcadaFilter", alcada);
        model.addAttribute("statusFilter", status);
        model.addAttribute("cargosDisponiveis", cargosDisponiveis);
        model.addAttribute("setoresDisponiveis", setoresDisponiveis);
        return "usuarios/usuarios";
    }

    @PostMapping({"/usuarios/salvar", "/usuarios/salvar/"})
    @Transactional
    public String salvarUsuario(HttpServletRequest request, RedirectAttributes ra) {
        String idStr = param(request, "user_id");
        String username = param(request, "username");
        String firstName = param(request, "first_name");
        String lastName = param(request, "last_name");
        String email = param(request, "email");
        String cargo = param(request, "cargo").isEmpty() ? "Analista de Crédito" : param(request, "cargo");
        String setor = param(request, "setor").isEmpty() ? "Crédito" : param(request, "setor");
        int nivel = FormatUtils.parseInt(param(request, "nivel_votacao"), 1);
        String senha = param(request, "password");

        boolean podeCadastrar = "on".equals(request.getParameter("pode_cadastrar_proposta"));
        boolean podeAnalisar = "on".equals(request.getParameter("pode_analisar_proposta"));
        boolean podeHistorico = "on".equals(request.getParameter("pode_consultar_historico"));
        boolean podeParametros = "on".equals(request.getParameter("pode_gerenciar_parametros"));
        boolean podeInstituicao = "on".equals(request.getParameter("pode_gerenciar_instituicao"));
        boolean podeUsuarios = "on".equals(request.getParameter("pode_gerenciar_usuarios"));
        boolean isActive = "on".equals(request.getParameter("is_active"));

        Usuario u;
        if (!idStr.isEmpty()) {
            u = usuarioRepository.findWithAgenciasById(Long.parseLong(idStr)).orElseThrow();
            u.setFirstName(firstName);
            u.setLastName(lastName);
            u.setEmail(email);
            u.setActive(isActive);
            if (!podeUsuarios && !"admin".equals(u.getUsername())) {
                u.setSuperuser(false);
            }
            if (!senha.isEmpty()) {
                u.setPasswordHash(passwordService.hash(senha));
            }
        } else {
            if (usuarioRepository.existsByUsername(username)) {
                ra.addFlashAttribute("msgError", "Usuário '" + username + "' já existe.");
                return "redirect:/usuarios";
            }
            u = new Usuario();
            u.setUsername(username);
            u.setPasswordHash(passwordService.hash(senha.isEmpty() ? "123456" : senha));
            u.setFirstName(firstName);
            u.setLastName(lastName);
            u.setEmail(email);
            u.setActive(isActive);
            u.setSuperuser(false);
        }

        u.setCargo(cargo);
        u.setSetor(setor);
        u.setNivelVotacaoAutorizado(Math.max(1, Math.min(4, nivel)));
        u.setPodeCadastrarProposta(podeCadastrar);
        u.setPodeAnalisarProposta(podeAnalisar);
        u.setPodeConsultarHistorico(podeHistorico);
        u.setPodeGerenciarParametros(podeParametros);
        u.setPodeGerenciarInstituicao(podeInstituicao);
        u.setPodeGerenciarUsuarios(podeUsuarios);

        String[] agIds = request.getParameterValues("agencias");
        Set<Agencia> setAg = new HashSet<>();
        if (agIds != null) {
            for (String aid : agIds) {
                agenciaRepository.findById(Long.parseLong(aid)).ifPresent(setAg::add);
            }
        }
        u.setAgencias(setAg);
        u = usuarioRepository.save(u);

        ra.addFlashAttribute("msgSuccess", "Usuário " + u.getFullName() + " salvo com sucesso!");
        return "redirect:/usuarios?user_id=" + u.getId();
    }

    @GetMapping({"/usuarios/{id}/status", "/usuarios/{id}/status/"})
    @Transactional
    public String alternarStatusUsuario(@PathVariable Long id, HttpServletRequest request, RedirectAttributes ra) {
        Usuario current = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        Usuario target = usuarioRepository.findById(id).orElse(null);
        if (target != null) {
            if (target.getId().equals(current.getId())) {
                ra.addFlashAttribute("msgError", "Você não pode desativar seu próprio usuário em sessão.");
            } else {
                target.setActive(!Boolean.TRUE.equals(target.getActive()));
                usuarioRepository.save(target);
                ra.addFlashAttribute("msgSuccess", "Usuário " + target.getUsername() + " " + (target.getActive() ? "ativado" : "desativado") + " com sucesso.");
            }
        }
        return "redirect:/usuarios?user_id=" + id;
    }

    private String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v != null ? v.trim() : "";
    }
}
