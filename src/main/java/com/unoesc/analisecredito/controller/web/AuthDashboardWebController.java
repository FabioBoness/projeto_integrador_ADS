package com.unoesc.analisecredito.controller.web;

import com.unoesc.analisecredito.config.AuthInterceptor;
import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.domain.entity.Usuario;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.repository.ClienteRepository;
import com.unoesc.analisecredito.repository.LinhaCreditoRepository;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import com.unoesc.analisecredito.repository.UsuarioRepository;
import com.unoesc.analisecredito.service.PasswordService;
import com.unoesc.analisecredito.service.VotacaoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Controlador web de autenticação (login/logout), Dashboard inicial e busca rápida de clientes.
 */
@Controller
public class AuthDashboardWebController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordService passwordService;
    private final PropostaCreditoRepository propostaRepository;
    private final LinhaCreditoRepository linhaRepository;
    private final ClienteRepository clienteRepository;
    private final VotacaoService votacaoService;

    public AuthDashboardWebController(
            UsuarioRepository usuarioRepository,
            PasswordService passwordService,
            PropostaCreditoRepository propostaRepository,
            LinhaCreditoRepository linhaRepository,
            ClienteRepository clienteRepository,
            VotacaoService votacaoService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordService = passwordService;
        this.propostaRepository = propostaRepository;
        this.linhaRepository = linhaRepository;
        this.clienteRepository = clienteRepository;
        this.votacaoService = votacaoService;
    }

    @GetMapping("/")
    public String dashboard(HttpServletRequest request, Model model) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        boolean visaoGeral = user.temVisaoGeral();

        List<PropostaCredito> todas = propostaRepository.findAllByOrderByDataCadastroDesc();
        List<PropostaCredito> visiveis = new ArrayList<>();
        Map<Long, VotacaoService.EstadoVotacaoDTO> estadosMap = new HashMap<>();

        for (PropostaCredito p : todas) {
            VotacaoService.EstadoVotacaoDTO estado = votacaoService.avaliarEstadoVotacao(p);
            if (visaoGeral || votacaoService.usuarioPodeVisualizarProposta(p, user, estado)) {
                visiveis.add(p);
                estadosMap.put(p.getId(), estado);
            }
        }

        long totalAnalise = visiveis.stream().filter(p -> p.getStatus() == StatusProposta.EM_ANALISE).count();
        long totalAprovadas = visiveis.stream().filter(p -> p.getStatus() == StatusProposta.APROVADO).count();
        long totalReprovadas = visiveis.stream().filter(p -> p.getStatus() == StatusProposta.REPROVADO).count();
        long totalRessalva = visiveis.stream().filter(p -> p.getStatus() == StatusProposta.APROVADO_COM_RESSALVA).count();
        long totalGeral = visiveis.size();
        double divisor = totalGeral > 0 ? totalGeral : 1.0;

        List<LinhaCredito> linhas = linhaRepository.findByAtivaTrueOrderByNomeAsc();
        List<String> linhasLabels = new ArrayList<>();
        List<Long> linhasCounts = new ArrayList<>();
        for (LinhaCredito l : linhas) {
            long qtd = visiveis.stream()
                .filter(p -> {
                    LinhaCredito lc = p.getOperacao() != null ? p.getOperacao().getLinhaCredito() : p.getLinhaCredito();
                    return lc != null && l.getId().equals(lc.getId());
                })
                .count();
            linhasLabels.add(l.getNome());
            linhasCounts.add(qtd);
        }

        List<PropostaCredito> recentes = visiveis.stream().limit(8).toList();

        model.addAttribute("visaoGeral", visaoGeral);
        model.addAttribute("totalAnalise", totalAnalise);
        model.addAttribute("totalAprovadas", totalAprovadas);
        model.addAttribute("totalReprovadas", totalReprovadas);
        model.addAttribute("totalRessalva", totalRessalva);
        model.addAttribute("totalGeral", totalGeral);
        model.addAttribute("percAnalise", Math.round((totalAnalise / divisor) * 1000.0) / 10.0);
        model.addAttribute("percAprovadas", Math.round((totalAprovadas / divisor) * 1000.0) / 10.0);
        model.addAttribute("percReprovadas", Math.round((totalReprovadas / divisor) * 1000.0) / 10.0);
        model.addAttribute("percRessalva", Math.round((totalRessalva / divisor) * 1000.0) / 10.0);
        model.addAttribute("linhasLabels", linhasLabels);
        model.addAttribute("linhasCounts", linhasCounts);
        model.addAttribute("propostasRecentes", recentes);
        model.addAttribute("estadosMap", estadosMap);
        return "core/dashboard";
    }

    @GetMapping({"/login", "/login/"})
    public String loginForm(@RequestParam(required = false) String next, HttpSession session, Model model) {
        if (session.getAttribute(AuthInterceptor.SESSION_USER_ID) != null) {
            return "redirect:/";
        }
        model.addAttribute("next", next);
        return "core/login";
    }

    @PostMapping({"/login", "/login/"})
    public String loginSubmit(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(required = false) String next,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Usuario user = usuarioRepository.findByUsername(username.trim()).orElse(null);
        if (user != null && Boolean.TRUE.equals(user.getActive()) && passwordService.matches(password, user.getPasswordHash())) {
            session.setAttribute(AuthInterceptor.SESSION_USER_ID, user.getId());
            String nome = (user.getFirstName() != null && !user.getFirstName().isBlank()) ? user.getFirstName() : user.getUsername();
            redirectAttributes.addFlashAttribute("msgSuccess", "Bem-vindo(a), " + nome + "!");
            if (next != null && next.startsWith("/") && !next.startsWith("//") && !next.startsWith("/login")) {
                return "redirect:" + next;
            }
            return "redirect:/";
        }
        redirectAttributes.addFlashAttribute("msgError", "Usuário ou senha inválidos.");
        return "redirect:/login";
    }

    @GetMapping({"/logout", "/logout/"})
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("msgInfo", "Sessão encerrada com sucesso.");
        return "redirect:/login";
    }

    @GetMapping({"/api/clientes/buscar", "/api/clientes/buscar/"})
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiBuscarClientes(@RequestParam(defaultValue = "") String q) {
        String termo = q.trim();
        if (termo.isEmpty()) {
            return ResponseEntity.ok(Map.of("clientes", List.of(), "aviso", ""));
        }

        boolean ehDoc = termo.matches("[\\d.\\-/\\s]+");
        List<Cliente> encontrados;
        if (ehDoc) {
            String digitos = termo.replaceAll("\\D", "");
            if (digitos.length() != 11 && digitos.length() != 14) {
                return ResponseEntity.ok(Map.of(
                    "clientes", List.of(),
                    "aviso", "Para buscar por CPF ou CNPJ, informe o número completo (11 dígitos para CPF ou 14 dígitos para CNPJ)."
                ));
            }
            encontrados = clienteRepository.findAllByOrderByNomeAsc().stream()
                .filter(c -> c.getCpfCnpj() != null && c.getCpfCnpj().replaceAll("\\D", "").equals(digitos))
                .limit(20)
                .toList();
        } else {
            encontrados = clienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(termo).stream()
                .limit(20)
                .toList();
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Cliente c : encontrados) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("nome", c.getNome());
            item.put("cpf_cnpj", c.getCpfCnpj());
            item.put("tipo_pessoa", c.getTipoPessoa().name());
            item.put("tipo_pessoa_display", c.getTipoPessoa().getDescricao());
            item.put("telefone", c.getTelefone() != null ? c.getTelefone() : "");
            item.put("email", c.getEmail() != null ? c.getEmail() : "");
            item.put("renda_mensal", String.format(Locale.US, "%.2f", c.getRendaMensal()));
            item.put("despesa_mensal", String.format(Locale.US, "%.2f", c.getDespesaMensal()));
            item.put("endividamento_atual", String.format(Locale.US, "%.2f", c.getEndividamentoAtual()));
            item.put("patrimonio_total", String.format(Locale.US, "%.2f", c.getPatrimonioTotal()));
            item.put("score", c.getScore());
            item.put("rating", c.getRating());
            data.add(item);
        }

        return ResponseEntity.ok(Map.of("clientes", data, "aviso", ""));
    }

    @GetMapping("/api/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
            "aplicacao", "Sistema de Análise e Risco de Crédito",
            "status", "ONLINE",
            "swagger", "/swagger-ui/index.html",
            "timestamp", LocalDateTime.now()
        ));
    }
}
