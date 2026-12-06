package com.unoesc.analisecredito.controller.web;

import com.unoesc.analisecredito.config.AuthInterceptor;
import com.unoesc.analisecredito.domain.entity.*;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.repository.*;
import com.unoesc.analisecredito.service.AnaliseMotorCompletoService;
import com.unoesc.analisecredito.service.VotacaoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Controlador web do módulo Análise de Propostas ({@code /analises}, {@code /analises/{id}}),
 * registro de votos por alçada Melhor de 3 e upload/download de documentos.
 */
@Controller
public class AnaliseWebController {

    private final PropostaCreditoRepository propostaRepository;
    private final GarantiaRepository garantiaRepository;
    private final VotoAnaliseRepository votoRepository;
    private final DocumentoPropostaRepository documentoRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final RegraDocumentacaoLinhaRepository regraDocRepository;
    private final AnaliseMotorCompletoService motorService;
    private final VotacaoService votacaoService;

    public AnaliseWebController(
            PropostaCreditoRepository propostaRepository,
            GarantiaRepository garantiaRepository,
            VotoAnaliseRepository votoRepository,
            DocumentoPropostaRepository documentoRepository,
            TipoDocumentoRepository tipoDocumentoRepository,
            RegraDocumentacaoLinhaRepository regraDocRepository,
            AnaliseMotorCompletoService motorService,
            VotacaoService votacaoService) {
        this.propostaRepository = propostaRepository;
        this.garantiaRepository = garantiaRepository;
        this.votoRepository = votoRepository;
        this.documentoRepository = documentoRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.regraDocRepository = regraDocRepository;
        this.motorService = motorService;
        this.votacaoService = votacaoService;
    }

    @GetMapping({"/analises", "/analises/"})
    public String lista(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            HttpServletRequest request,
            Model model,
            RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_analisar_proposta")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado à Análise de Propostas.");
            return "redirect:/";
        }

        boolean visaoGeral = user.temVisaoGeral();
        String termo = q.trim().toLowerCase(Locale.ROOT);
        String digitos = q.replaceAll("\\D", "");

        List<PropostaCredito> lista = new ArrayList<>();
        Map<Long, VotacaoService.EstadoVotacaoDTO> estadosMap = new HashMap<>();

        for (PropostaCredito p : propostaRepository.findAllByOrderByDataCadastroDesc()) {
            if (!termo.isEmpty()) {
                String nome = p.getCliente().getNome().toLowerCase(Locale.ROOT);
                String doc = p.getCliente().getCpfCnpj() != null ? p.getCliente().getCpfCnpj().toLowerCase(Locale.ROOT) : "";
                String num = p.getNumeroProposta().toLowerCase(Locale.ROOT);
                boolean match = nome.contains(termo) || doc.contains(termo) || num.contains(termo)
                    || (!digitos.isEmpty() && doc.replaceAll("\\D", "").contains(digitos));
                if (!match) continue;
            }
            if (!status.isBlank() && !status.equals(p.getStatus().name())) continue;

            VotacaoService.EstadoVotacaoDTO estado = votacaoService.avaliarEstadoVotacao(p);
            if (!visaoGeral && !votacaoService.propostaPendenteVotoUsuario(p, user, estado)) {
                continue;
            }
            lista.add(p);
            estadosMap.put(p.getId(), estado);
        }

        model.addAttribute("propostas", lista);
        model.addAttribute("estadosMap", estadosMap);
        model.addAttribute("q", q);
        model.addAttribute("statusFilter", status);
        model.addAttribute("visaoGeral", visaoGeral);
        model.addAttribute("nivelAutorizado", user.getNivelVotacaoAutorizado());
        return "analises/analise_lista";
    }

    @GetMapping({"/analises/{id}", "/analises/{id}/"})
    @Transactional
    public String detalhe(@PathVariable Long id, HttpServletRequest request, Model model, RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_analisar_proposta")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado.");
            return "redirect:/";
        }

        PropostaCredito proposta = propostaRepository.findWithDetailsById(id).orElse(null);
        if (proposta == null) {
            ra.addFlashAttribute("msgError", "Proposta não encontrada.");
            return "redirect:/analises";
        }

        AnaliseMotorCompletoService.AnaliseCompletaResult dadosMotor = motorService.executarAnaliseCompleta(proposta);
        VotacaoService.EstadoVotacaoDTO estadoVotacao = votacaoService.avaliarEstadoVotacao(proposta);

        if (!votacaoService.usuarioPodeVisualizarProposta(proposta, user, estadoVotacao)) {
            ra.addFlashAttribute("msgError", "Você não tem permissão para visualizar esta proposta.");
            return "redirect:/analises";
        }

        List<VotoAnalise> votosRegistrados = votoRepository.findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(id);
        Integer proximoNivel = estadoVotacao.nivelAtual();
        int nivelAutorizado = user.getNivelVotacaoAutorizado() != null ? user.getNivelVotacaoAutorizado() : 1;
        boolean analiseConcluida = estadoVotacao.concluida() || proposta.getStatus() != StatusProposta.EM_ANALISE;
        boolean jaVotouNivel = proximoNivel != null && votosRegistrados.stream()
            .anyMatch(v -> proximoNivel.equals(v.getNivelVotacao()) && v.getUsuario().getId().equals(user.getId()));
        boolean podeVotarNivel = !analiseConcluida && proximoNivel != null && !jaVotouNivel
            && (proximoNivel <= nivelAutorizado || Boolean.TRUE.equals(user.getSuperuser()));

        // Histórico do proponente
        List<PropostaCredito> outras = propostaRepository.findByClienteIdOrderByDataCadastroDesc(proposta.getCliente().getId())
            .stream().filter(p -> !p.getId().equals(id)).toList();
        long histAprovadas = outras.stream().filter(p -> p.getStatus() == StatusProposta.APROVADO || p.getStatus() == StatusProposta.APROVADO_COM_RESSALVA).count();
        long histReprovadas = outras.stream().filter(p -> p.getStatus() == StatusProposta.REPROVADO).count();
        boolean possuiRestricao = Boolean.TRUE.equals(proposta.getCliente().getInadimplenciaInterna())
            || Boolean.TRUE.equals(proposta.getCliente().getInadimplenciaMercado());

        // Garantias
        List<Garantia> garantias = proposta.getOperacao() != null
            ? garantiaRepository.findByOperacaoId(proposta.getOperacao().getId())
            : List.of();

        // Documentos
        LinhaCredito linhaOp = proposta.getOperacao() != null ? proposta.getOperacao().getLinhaCredito() : proposta.getLinhaCredito();
        List<RegraDocumentacaoLinha> regrasDoc = linhaOp != null
            ? regraDocRepository.findByLinhaCreditoIdOrderByObrigatoriedadeAscTipoDocumentoNomeAsc(linhaOp.getId())
            : List.of();
        Map<String, RegraDocumentacaoLinha> regrasPorNome = new HashMap<>();
        for (RegraDocumentacaoLinha r : regrasDoc) {
            regrasPorNome.put(r.getTipoDocumento().getNome().toLowerCase(Locale.ROOT), r);
        }

        List<DocumentoProposta> documentos = documentoRepository.findByPropostaIdOrderByTipoDocumentoAsc(id);
        if (documentos.isEmpty()) {
            if (!regrasDoc.isEmpty()) {
                for (RegraDocumentacaoLinha r : regrasDoc) {
                    DocumentoProposta d = new DocumentoProposta();
                    d.setProposta(proposta);
                    d.setTipoDocumento(r.getTipoDocumento().getNome());
                    d.setStatus("PENDENTE");
                    d.setObrigatorio("OBRIGATORIO".equals(r.getObrigatoriedade()));
                    documentoRepository.save(d);
                }
            } else {
                for (String t : List.of("RG e CPF", "Comprovante de Residência", "Comprovante de Renda", "Declaração de IR", "Matrícula do Imóvel")) {
                    DocumentoProposta d = new DocumentoProposta();
                    d.setProposta(proposta);
                    d.setTipoDocumento(t);
                    d.setStatus(List.of("RG e CPF", "Comprovante de Residência", "Comprovante de Renda").contains(t) ? "EMITIDO" : "PENDENTE");
                    d.setObrigatorio(true);
                    documentoRepository.save(d);
                }
            }
            documentos = documentoRepository.findByPropostaIdOrderByTipoDocumentoAsc(id);
        }

        List<String> docsPendentes = documentos.stream()
            .filter(d -> Boolean.TRUE.equals(d.getObrigatorio()) && !"EMITIDO".equals(d.getStatus()))
            .map(DocumentoProposta::getTipoDocumento)
            .toList();

        List<Map<String, String>> tiposUpload = new ArrayList<>();
        for (TipoDocumento td : tipoDocumentoRepository.findByAtivoTrueOrderByNomeAsc()) {
            RegraDocumentacaoLinha rm = regrasPorNome.get(td.getNome().toLowerCase(Locale.ROOT));
            tiposUpload.add(Map.of(
                "nome", td.getNome(),
                "exigencia", rm != null ? rm.getObrigatoriedade() : ""
            ));
        }

        // Navegação anterior/próxima
        List<PropostaCredito> ordenadas = propostaRepository.findAllByOrderByDataCadastroDesc().stream()
            .sorted(Comparator.comparing(PropostaCredito::getId))
            .filter(p -> votacaoService.usuarioPodeVisualizarProposta(p, user, null))
            .toList();
        PropostaCredito anterior = null;
        PropostaCredito proxima = null;
        for (int i = 0; i < ordenadas.size(); i++) {
            if (ordenadas.get(i).getId().equals(id)) {
                if (i > 0) anterior = ordenadas.get(i - 1);
                if (i < ordenadas.size() - 1) proxima = ordenadas.get(i + 1);
                break;
            }
        }

        model.addAttribute("proposta", proposta);
        model.addAttribute("garantias", garantias);
        model.addAttribute("analise", dadosMotor.analise());
        model.addAttribute("simulacao", dadosMotor.simulacao());
        model.addAttribute("pontuacaoFinal", dadosMotor.pontuacaoFinal());
        model.addAttribute("classificacaoRisco", dadosMotor.classificacaoRisco());
        model.addAttribute("recomendacao", dadosMotor.recomendacao());
        model.addAttribute("fatoresAvaliados", dadosMotor.fatoresAvaliados());
        model.addAttribute("alertasEnquadramento", dadosMotor.alertasEnquadramento());
        model.addAttribute("histTotalAnteriores", outras.size());
        model.addAttribute("histAprovadas", histAprovadas);
        model.addAttribute("histReprovadas", histReprovadas);
        model.addAttribute("histPossuiRestricao", possuiRestricao);
        model.addAttribute("votosRegistrados", votosRegistrados);
        model.addAttribute("estadoVotacao", estadoVotacao);
        model.addAttribute("proximoNivel", proximoNivel);
        model.addAttribute("nivelAtualInfo", estadoVotacao.nivelAtualInfo());
        model.addAttribute("nivelAutorizado", nivelAutorizado);
        model.addAttribute("usuarioJaVotouNivelAtual", jaVotouNivel);
        model.addAttribute("podeVotarNivelAtual", podeVotarNivel);
        model.addAttribute("analiseConcluida", analiseConcluida);
        model.addAttribute("documentos", documentos);
        model.addAttribute("documentosObrigatoriosPendentes", docsPendentes);
        model.addAttribute("tiposDocumentoUpload", tiposUpload);
        model.addAttribute("propostaAnterior", anterior);
        model.addAttribute("propostaProxima", proxima);
        return "analises/analise_detalhe";
    }

    @PostMapping({"/analises/{id}/votar", "/analises/{id}/votar/"})
    public String votar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "") String voto,
            @RequestParam(defaultValue = "") String parecer,
            @RequestParam(name = "nivel_votacao", required = false) Integer nivelVotacao,
            HttpServletRequest request,
            RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_analisar_proposta")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado.");
            return "redirect:/";
        }

        PropostaCredito proposta = propostaRepository.findWithDetailsById(id).orElse(null);
        if (proposta == null) {
            ra.addFlashAttribute("msgError", "Proposta não encontrada.");
            return "redirect:/analises";
        }
        if (voto.isBlank()) {
            ra.addFlashAttribute("msgError", "Por favor, selecione uma decisão para o voto (Aprovar, Com Ressalva ou Reprovar).");
            return "redirect:/analises/" + id + "#votacao";
        }
        try {
            VotoAnalise salvo = votacaoService.registrarVoto(proposta, user, voto, parecer, nivelVotacao);
            ra.addFlashAttribute("msgSuccess", "Voto de nível " + salvo.getNivelVotacao() + " registrado com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("msgError", ex.getMessage());
        }
        return "redirect:/analises/" + id + "#votacao";
    }

    @PostMapping({"/analises/{id}/documento", "/analises/{id}/documento/"})
    @Transactional
    public String uploadDocumento(
            @PathVariable Long id,
            @RequestParam(name = "tipo_documento", defaultValue = "Documento Geral") String tipoDocumento,
            @RequestParam(name = "arquivo", required = false) MultipartFile arquivo,
            @RequestParam(defaultValue = "") String observacao,
            HttpServletRequest request,
            RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_analisar_proposta")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado.");
            return "redirect:/";
        }

        PropostaCredito proposta = propostaRepository.findWithDetailsById(id).orElse(null);
        if (proposta == null) {
            ra.addFlashAttribute("msgError", "Proposta não encontrada.");
            return "redirect:/analises";
        }

        if (arquivo == null || arquivo.isEmpty()) {
            ra.addFlashAttribute("msgWarning", "Nenhum arquivo foi selecionado.");
            return "redirect:/analises/" + id + "#documentos";
        }

        try {
            boolean obrigatorio = false;
            LinhaCredito lc = proposta.getOperacao() != null ? proposta.getOperacao().getLinhaCredito() : proposta.getLinhaCredito();
            if (lc != null) {
                RegraDocumentacaoLinha r = regraDocRepository.findFirstByLinhaCreditoIdAndTipoDocumentoNomeIgnoreCase(lc.getId(), tipoDocumento).orElse(null);
                if (r != null) obrigatorio = "OBRIGATORIO".equals(r.getObrigatoriedade());
            }

            DocumentoProposta doc = documentoRepository.findFirstByPropostaIdAndTipoDocumentoIgnoreCase(id, tipoDocumento)
                .orElseGet(DocumentoProposta::new);
            doc.setProposta(proposta);
            doc.setTipoDocumento(tipoDocumento);
            doc.setNomeArquivo(arquivo.getOriginalFilename());
            doc.setContentType(arquivo.getContentType());
            doc.setConteudoArquivo(arquivo.getBytes());
            doc.setStatus("EMITIDO");
            doc.setDataEnvio(LocalDateTime.now());
            if (doc.getId() == null) doc.setObrigatorio(obrigatorio);
            if (!observacao.isBlank()) doc.setObservacao(observacao.trim());
            documentoRepository.save(doc);
            ra.addFlashAttribute("msgSuccess", "Documento '" + tipoDocumento + "' anexado com sucesso!");
        } catch (IOException ex) {
            ra.addFlashAttribute("msgError", "Erro ao salvar documento: " + ex.getMessage());
        }
        return "redirect:/analises/" + id + "#documentos";
    }

    @GetMapping("/documentos/{docId}/download")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> downloadDocumento(@PathVariable Long docId) {
        DocumentoProposta doc = documentoRepository.findById(docId).orElse(null);
        if (doc == null || doc.getConteudoArquivo() == null) {
            return ResponseEntity.notFound().build();
        }
        String ct = doc.getContentType() != null && !doc.getContentType().isBlank()
            ? doc.getContentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        String nome = doc.getNomeArquivo() != null ? doc.getNomeArquivo() : "documento";
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(ct))
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + nome + "\"")
            .body(doc.getConteudoArquivo());
    }
}
