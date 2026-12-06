package com.unoesc.analisecredito.controller.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unoesc.analisecredito.config.AuthInterceptor;
import com.unoesc.analisecredito.domain.entity.*;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.repository.*;
import com.unoesc.analisecredito.service.AnaliseMotorCompletoService;
import com.unoesc.analisecredito.service.FormatUtils;
import com.unoesc.analisecredito.service.VotacaoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Controlador web dos módulos Cadastro de Proposta ({@code /propostas/novo})
 * e Histórico de Análises ({@code /historico} com filtros e exportação CSV).
 */
@Controller
public class PropostaWebController {

    private static final List<Map.Entry<String, String>> SISTEMAS_CHOICES = List.of(
        Map.entry("SAC_PRE", "SAC Pré-fixado"),
        Map.entry("SAC_POS", "SAC Pós-fixado"),
        Map.entry("PRICE", "Price"),
        Map.entry("SPV", "SPV")
    );

    private static final List<Map.Entry<String, String>> TIPOS_GARANTIA_CHOICES = List.of(
        Map.entry("Aval / Fiança", "Aval / Fiança Solidária"),
        Map.entry("Alienação Fiduciária", "Alienação Fiduciária (Real)"),
        Map.entry("Hipoteca", "Hipoteca Imobiliária (Real)"),
        Map.entry("Penhor agrícola", "Penhor Agrícola / Mercantil (Real)"),
        Map.entry("Aplicação Financeira", "Aplicação Financeira / Cessão (Real)")
    );

    private final LinhaCreditoRepository linhaRepository;
    private final ParametroCreditoRepository parametroRepository;
    private final RegraDocumentacaoLinhaRepository regraDocRepository;
    private final ClienteRepository clienteRepository;
    private final AgenciaRepository agenciaRepository;
    private final OperacaoCreditoRepository operacaoRepository;
    private final GarantiaRepository garantiaRepository;
    private final PropostaCreditoRepository propostaRepository;
    private final DocumentoPropostaRepository documentoRepository;
    private final VotoAnaliseRepository votoRepository;
    private final AnaliseMotorCompletoService motorService;
    private final VotacaoService votacaoService;
    private final ObjectMapper objectMapper;

    public PropostaWebController(
            LinhaCreditoRepository linhaRepository,
            ParametroCreditoRepository parametroRepository,
            RegraDocumentacaoLinhaRepository regraDocRepository,
            ClienteRepository clienteRepository,
            AgenciaRepository agenciaRepository,
            OperacaoCreditoRepository operacaoRepository,
            GarantiaRepository garantiaRepository,
            PropostaCreditoRepository propostaRepository,
            DocumentoPropostaRepository documentoRepository,
            VotoAnaliseRepository votoRepository,
            AnaliseMotorCompletoService motorService,
            VotacaoService votacaoService,
            ObjectMapper objectMapper) {
        this.linhaRepository = linhaRepository;
        this.parametroRepository = parametroRepository;
        this.regraDocRepository = regraDocRepository;
        this.clienteRepository = clienteRepository;
        this.agenciaRepository = agenciaRepository;
        this.operacaoRepository = operacaoRepository;
        this.garantiaRepository = garantiaRepository;
        this.propostaRepository = propostaRepository;
        this.documentoRepository = documentoRepository;
        this.votoRepository = votoRepository;
        this.motorService = motorService;
        this.votacaoService = votacaoService;
        this.objectMapper = objectMapper;
    }

    @GetMapping({"/propostas/novo", "/propostas/novo/"})
    public String propostaCreateForm(HttpServletRequest request, Model model, RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_cadastrar_proposta")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado: seu perfil não possui permissão para cadastrar propostas.");
            return "redirect:/";
        }
        popularModeloFormulario(model, Map.of());
        return "propostas/proposta_form";
    }

    @PostMapping({"/propostas/novo", "/propostas/novo/"})
    @Transactional
    public String propostaCreateSubmit(
            HttpServletRequest request,
            Model model,
            RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_cadastrar_proposta")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado.");
            return "redirect:/";
        }

        Map<String, String> formData = extrairFormData(request);
        List<String> erros = new ArrayList<>();

        Long clienteId = parseLong(formData.get("cliente_id"));
        Cliente cliente = clienteId != null ? clienteRepository.findById(clienteId).orElse(null) : null;
        if (cliente == null) {
            erros.add("Selecione um cliente cadastrado utilizando o botão de busca.");
        }

        Long linhaId = parseLong(formData.get("linha_credito_id"));
        LinhaCredito linha = linhaId != null ? linhaRepository.findById(linhaId).orElse(null) : null;
        if (linha == null || !Boolean.TRUE.equals(linha.getAtiva())) {
            erros.add("Selecione uma linha de crédito ativa.");
        }

        BigDecimal valorSolicitado = FormatUtils.parseDecimal(formData.get("valor_solicitado"), null);
        Integer prazoMeses = FormatUtils.parseInt(formData.get("prazo_meses"), null);
        BigDecimal taxaJuros = FormatUtils.parseDecimal(formData.get("taxa_juros"), null);
        String sistemaStr = formData.getOrDefault("sistema_amortizacao", "").trim();
        Integer carenciaMeses = FormatUtils.parseInt(formData.get("carencia_meses"), 0);
        String parecerProponente = formData.getOrDefault("parecer_proponente", "").trim();

        if (valorSolicitado == null || valorSolicitado.compareTo(BigDecimal.ZERO) <= 0) erros.add("Informe o valor solicitado da proposta.");
        if (prazoMeses == null || prazoMeses < 1) erros.add("Informe o prazo em meses da proposta.");
        if (taxaJuros == null || taxaJuros.compareTo(BigDecimal.ZERO) < 0) erros.add("Informe a taxa de juros (% a.m.) da proposta.");
        if (sistemaStr.isEmpty()) erros.add("Selecione o sistema de amortização da proposta.");

        ParametroCredito param = linha != null ? parametroRepository.findFirstByLinhaCreditoIdAndAtivoTrue(linha.getId()).orElse(null) : null;
        List<RegraDocumentacaoLinha> regrasDoc = linha != null
            ? regraDocRepository.findByLinhaCreditoIdOrderByObrigatoriedadeAscTipoDocumentoNomeAsc(linha.getId())
            : List.of();

        TaxaMercado indexadorOp = null;
        if (param != null && erros.isEmpty()) {
            if (valorSolicitado.compareTo(param.getValorMinimoOperacao()) < 0 || valorSolicitado.compareTo(param.getValorMaximoOperacao()) > 0) {
                erros.add("O valor solicitado está fora dos limites da linha '" + linha.getNome() + "'.");
            }
            if (prazoMeses < param.getPrazoMinimoMeses() || prazoMeses > param.getPrazoMaximoMeses()) {
                erros.add("O prazo deve estar entre " + param.getPrazoMinimoMeses() + " e " + param.getPrazoMaximoMeses() + " meses para a linha '" + linha.getNome() + "'.");
            }
            if (carenciaMeses < param.getCarenciaMinimaMeses() || carenciaMeses > param.getCarenciaMaximaMeses()) {
                erros.add("A carência deve estar entre " + param.getCarenciaMinimaMeses() + " e " + param.getCarenciaMaximaMeses() + " meses para a linha '" + linha.getNome() + "'.");
            }
            if (taxaJuros.compareTo(param.getTaxaJurosMinima()) < 0) {
                erros.add("A taxa de juros não pode ser inferior à taxa mínima da linha (" + param.getTaxaJurosMinima() + "% a.m.).");
            }
            if (param.getTaxaJurosMaxima() != null && taxaJuros.compareTo(param.getTaxaJurosMaxima()) > 0) {
                erros.add("A taxa de juros não pode ser superior à taxa máxima da linha (" + param.getTaxaJurosMaxima() + "% a.m.).");
            }
            List<String> aceitos = param.getSistemasList();
            if (!aceitos.isEmpty() && !aceitos.contains(sistemaStr)) {
                erros.add("Sistema de amortização não permitido para a linha '" + linha.getNome() + "'.");
            }
            SistemaAmortizacao sistemaEnum = SistemaAmortizacao.fromCode(sistemaStr);
            if (sistemaEnum.exigeIndexador()) {
                if (param.getIndexador() == null) {
                    erros.add("A linha '" + linha.getNome() + "' exige um Indexador de Referência configurado para o sistema escolhido.");
                } else {
                    indexadorOp = param.getIndexador();
                }
            }
        }

        Map<String, MultipartFile> filesMap = request instanceof MultipartHttpServletRequest mp ? mp.getFileMap() : Map.of();
        if (!regrasDoc.isEmpty()) {
            List<String> faltantes = new ArrayList<>();
            for (RegraDocumentacaoLinha r : regrasDoc) {
                if ("OBRIGATORIO".equals(r.getObrigatoriedade())) {
                    MultipartFile f = filesMap.get("doc_tipo_" + r.getTipoDocumento().getId());
                    if (f == null || f.isEmpty()) {
                        faltantes.add(r.getTipoDocumento().getNome());
                    }
                }
            }
            if (!faltantes.isEmpty()) {
                erros.add("Anexe os documentos obrigatórios para a linha '" + linha.getNome() + "': " + String.join(", ", faltantes) + ".");
            }
        }

        if (!erros.isEmpty()) {
            model.addAttribute("msgError", String.join(" ", erros));
            popularModeloFormulario(model, formData);
            return "propostas/proposta_form";
        }

        Agencia agencia = agenciaRepository.findByAtivaTrueOrderByCodigoAsc().stream().findFirst()
            .orElseGet(() -> agenciaRepository.save(new Agencia("0001", "Agência Matriz", "Chapecó", "SC")));

        int anoAtual = LocalDate.now().getYear();
        long seq = propostaRepository.count() + 1;
        while (propostaRepository.existsByNumeroProposta(String.format("PROP-%04d", seq))
                || operacaoRepository.existsByNumeroContrato(String.format("CTR-%d-%04d", anoAtual, seq))) {
            seq++;
        }
        String numeroProposta = String.format("PROP-%04d", seq);
        String numeroContrato = String.format("CTR-%d-%04d", anoAtual, seq);
        SistemaAmortizacao sistemaEnum = SistemaAmortizacao.fromCode(sistemaStr);

        OperacaoCredito op = new OperacaoCredito();
        op.setNumeroContrato(numeroContrato);
        op.setCliente(cliente);
        op.setLinhaCredito(linha);
        op.setAgencia(agencia);
        op.setValorFinanciado(valorSolicitado);
        op.setTaxaJuros(taxaJuros);
        op.setPrazoMeses(prazoMeses);
        op.setSistemaAmortizacao(sistemaEnum);
        op.setIndexador(indexadorOp);
        op.setCarenciaMeses(carenciaMeses);
        op.setFinalidade("Operação vinculada a " + linha.getNome());
        op = operacaoRepository.save(op);

        String tipoGarantia = formData.getOrDefault("tipo_garantia", "").trim();
        BigDecimal valorGarantia = FormatUtils.parseDecimal(formData.get("valor_garantia"), BigDecimal.ZERO);
        if (!tipoGarantia.isEmpty() && valorGarantia.compareTo(BigDecimal.ZERO) > 0) {
            Garantia g = new Garantia();
            g.setOperacao(op);
            g.setTipoGarantia(tipoGarantia);
            g.setDescricao("Garantia informada na proposta " + numeroProposta);
            g.setValorGarantia(valorGarantia);
            g.setPercentualCobertura(valorGarantia.divide(valorSolicitado, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            garantiaRepository.save(g);
        }

        PropostaCredito proposta = new PropostaCredito();
        proposta.setNumeroProposta(numeroProposta);
        proposta.setOperacao(op);
        proposta.setCliente(cliente);
        proposta.setLinhaCredito(linha);
        proposta.setStatus(StatusProposta.EM_ANALISE);
        proposta.setValorSolicitado(valorSolicitado);
        proposta.setTaxaJurosMensal(taxaJuros);
        proposta.setPrazoMeses(prazoMeses);
        proposta.setSistemaAmortizacao(sistemaEnum);
        proposta.setValorGarantia(valorGarantia);
        proposta.setTipoGarantia(tipoGarantia.isEmpty() ? null : tipoGarantia);
        proposta.setParecerProponente(parecerProponente);
        proposta = propostaRepository.save(proposta);

        // Salvar documentos
        try {
            if (!regrasDoc.isEmpty()) {
                for (RegraDocumentacaoLinha r : regrasDoc) {
                    MultipartFile uploaded = filesMap.get("doc_tipo_" + r.getTipoDocumento().getId());
                    DocumentoProposta doc = new DocumentoProposta();
                    doc.setProposta(proposta);
                    doc.setTipoDocumento(r.getTipoDocumento().getNome());
                    doc.setObrigatorio("OBRIGATORIO".equals(r.getObrigatoriedade()));
                    if (uploaded != null && !uploaded.isEmpty()) {
                        doc.setNomeArquivo(uploaded.getOriginalFilename());
                        doc.setContentType(uploaded.getContentType());
                        doc.setConteudoArquivo(uploaded.getBytes());
                        doc.setStatus("EMITIDO");
                    } else {
                        doc.setStatus("PENDENTE");
                    }
                    documentoRepository.save(doc);
                }
            } else {
                for (Map.Entry<String, MultipartFile> entry : filesMap.entrySet()) {
                    MultipartFile uploaded = entry.getValue();
                    if (uploaded != null && !uploaded.isEmpty()) {
                        DocumentoProposta doc = new DocumentoProposta();
                        doc.setProposta(proposta);
                        doc.setTipoDocumento(entry.getKey().replace("_", " "));
                        doc.setNomeArquivo(uploaded.getOriginalFilename());
                        doc.setContentType(uploaded.getContentType());
                        doc.setConteudoArquivo(uploaded.getBytes());
                        doc.setStatus("EMITIDO");
                        doc.setObrigatorio(true);
                        documentoRepository.save(doc);
                    }
                }
            }
        } catch (IOException ex) {
            throw new RuntimeException("Erro ao armazenar arquivo anexado: " + ex.getMessage(), ex);
        }

        motorService.executarAnaliseCompleta(proposta);
        ra.addFlashAttribute("msgSuccess", "Proposta " + proposta.getNumeroProposta() + " cadastrada e enviada para análise com sucesso!");
        return "redirect:/analises/" + proposta.getId();
    }

    @GetMapping({"/historico", "/historico/"})
    public String historico(
            @RequestParam(defaultValue = "") String cliente,
            @RequestParam(defaultValue = "") String proposta,
            @RequestParam(defaultValue = "") String linha,
            @RequestParam(defaultValue = "") String sistema,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(name = "data_inicio", defaultValue = "") String dataInicio,
            @RequestParam(name = "data_fim", defaultValue = "") String dataFim,
            @RequestParam(name = "export", defaultValue = "") String export,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model,
            RedirectAttributes ra) throws IOException {

        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_consultar_historico")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado ao Histórico de Análises.");
            return "redirect:/";
        }

        boolean visaoGeral = user.temVisaoGeral();
        List<PropostaCredito> todas = propostaRepository.findAllByOrderByDataCadastroDesc();

        String qCli = cliente.trim().toLowerCase(Locale.ROOT);
        String qCliDig = cliente.replaceAll("\\D", "");
        String qProp = proposta.trim().toLowerCase(Locale.ROOT);
        Long linhaId = parseLong(linha);
        LocalDate dtIni = parseDate(dataInicio);
        LocalDate dtFim = parseDate(dataFim);

        List<PropostaCredito> filtradas = new ArrayList<>();
        Map<Long, VotacaoService.EstadoVotacaoDTO> estadosMap = new HashMap<>();

        for (PropostaCredito p : todas) {
            if (!visaoGeral && !votoRepository.existsByPropostaIdAndUsuarioId(p.getId(), user.getId())) {
                continue;
            }
            if (!qCli.isEmpty()) {
                String nome = p.getCliente().getNome().toLowerCase(Locale.ROOT);
                String doc = p.getCliente().getCpfCnpj() != null ? p.getCliente().getCpfCnpj().toLowerCase(Locale.ROOT) : "";
                String docDig = doc.replaceAll("\\D", "");
                boolean match = nome.contains(qCli) || doc.contains(qCli) || (!qCliDig.isEmpty() && docDig.contains(qCliDig));
                if (!match) continue;
            }
            if (!qProp.isEmpty() && !p.getNumeroProposta().toLowerCase(Locale.ROOT).contains(qProp)) continue;
            LinhaCredito lc = p.getOperacao() != null ? p.getOperacao().getLinhaCredito() : p.getLinhaCredito();
            if (linhaId != null && (lc == null || !linhaId.equals(lc.getId()))) continue;
            SistemaAmortizacao sist = p.getOperacao() != null ? p.getOperacao().getSistemaAmortizacao() : p.getSistemaAmortizacao();
            if (!sistema.isBlank() && (sist == null || !sistema.equals(sist.name()))) continue;
            if (!status.isBlank() && !status.equals(p.getStatus().name())) continue;
            if (dtIni != null && p.getDataCadastro().toLocalDate().isBefore(dtIni)) continue;
            if (dtFim != null && p.getDataCadastro().toLocalDate().isAfter(dtFim)) continue;

            filtradas.add(p);
            estadosMap.put(p.getId(), votacaoService.avaliarEstadoVotacao(p));
        }

        if ("csv".equalsIgnoreCase(export)) {
            exportarCsv(response, filtradas, estadosMap);
            return null;
        }

        model.addAttribute("propostas", filtradas);
        model.addAttribute("estadosMap", estadosMap);
        model.addAttribute("totalFiltradas", filtradas.size());
        model.addAttribute("visaoGeral", visaoGeral);
        model.addAttribute("linhasCredito", linhaRepository.findByAtivaTrueOrderByNomeAsc());
        model.addAttribute("sistemasChoices", SISTEMAS_CHOICES);
        model.addAttribute("fCliente", cliente);
        model.addAttribute("fProposta", proposta);
        model.addAttribute("fLinha", linha);
        model.addAttribute("fSistema", sistema);
        model.addAttribute("fStatus", status);
        model.addAttribute("fDataInicio", dataInicio);
        model.addAttribute("fDataFim", dataFim);
        return "propostas/historico";
    }

    private void exportarCsv(HttpServletResponse response, List<PropostaCredito> lista, Map<Long, VotacaoService.EstadoVotacaoDTO> estadosMap) throws IOException {
        String filename = "historico_propostas_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".csv";
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF'); // UTF-8 BOM para Excel
            writer.println("Nº Proposta;Data Cadastro;Cliente;CPF/CNPJ;Natureza;Linha de Crédito;Valor Solicitado;Prazo (m);Taxa (% a.m.);Sistema;Status;Alçada Exigida;Votos;Pontuação");
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            for (PropostaCredito p : lista) {
                LinhaCredito lc = p.getOperacao() != null ? p.getOperacao().getLinhaCredito() : p.getLinhaCredito();
                SistemaAmortizacao sist = p.getOperacao() != null ? p.getOperacao().getSistemaAmortizacao() : p.getSistemaAmortizacao();
                VotacaoService.EstadoVotacaoDTO est = estadosMap.get(p.getId());
                writer.printf("%s;%s;%s;%s;%s;%s;R$ %s;%d;%s%%;%s;%s;Nível %d;%s;%s%n",
                    p.getNumeroProposta(),
                    p.getDataCadastro().format(dtf),
                    p.getCliente().getNome().replace(";", ","),
                    p.getCliente().getCpfCnpj(),
                    p.getCliente().getTipoPessoa().getDescricao(),
                    lc != null ? lc.getNome().replace(";", ",") : "",
                    p.getValorSolicitado().toPlainString().replace(".", ","),
                    p.getPrazoMeses(),
                    p.getTaxaJurosMensal().toPlainString().replace(".", ","),
                    sist != null ? sist.getDescricao() : "",
                    p.getStatus().getDescricao(),
                    p.getNivelVotacaoExigido(),
                    est != null ? est.resumoCurto() : "",
                    p.getPontuacaoFinal() != null ? p.getPontuacaoFinal().toPlainString() : "-"
                );
            }
        }
    }

    private void popularModeloFormulario(Model model, Map<String, String> formData) {
        List<LinhaCredito> linhas = linhaRepository.findByAtivaTrueOrderByNomeAsc();
        Map<String, Object> config = new LinkedHashMap<>();
        Map<String, String> sistMap = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : SISTEMAS_CHOICES) sistMap.put(e.getKey(), e.getValue());

        for (LinhaCredito linha : linhas) {
            ParametroCredito param = parametroRepository.findFirstByLinhaCreditoIdAndAtivoTrue(linha.getId()).orElse(null);
            List<RegraDocumentacaoLinha> regrasDoc = regraDocRepository.findByLinhaCreditoIdOrderByObrigatoriedadeAscTipoDocumentoNomeAsc(linha.getId());

            List<Map<String, Object>> docsList = new ArrayList<>();
            for (RegraDocumentacaoLinha r : regrasDoc) {
                Map<String, Object> dm = new LinkedHashMap<>();
                dm.put("tipo_id", r.getTipoDocumento().getId());
                dm.put("nome", r.getTipoDocumento().getNome());
                dm.put("categoria", r.getTipoDocumento().getCategoria());
                dm.put("obrigatorio", "OBRIGATORIO".equals(r.getObrigatoriedade()));
                dm.put("validade", r.getValidadeRecomendada() != null && !r.getValidadeRecomendada().isBlank()
                    ? r.getValidadeRecomendada() : r.getTipoDocumento().getValidadeRecomendada());
                docsList.add(dm);
            }

            List<Map<String, String>> sistemasList = new ArrayList<>();
            List<String> aceitos = param != null ? param.getSistemasList() : List.of();
            if (aceitos.isEmpty()) {
                for (Map.Entry<String, String> e : SISTEMAS_CHOICES) {
                    sistemasList.add(Map.of("codigo", e.getKey(), "label", e.getValue()));
                }
            } else {
                for (String cod : aceitos) {
                    sistemasList.add(Map.of("codigo", cod, "label", sistMap.getOrDefault(cod, cod)));
                }
            }

            Map<String, Object> idxInfo = null;
            if (param != null && param.getIndexador() != null) {
                idxInfo = Map.of(
                    "id", param.getIndexador().getId(),
                    "nome", param.getIndexador().getNome(),
                    "valor_atual", param.getIndexador().getValorAtual().doubleValue(),
                    "periodicidade", param.getIndexador().getPeriodicidade()
                );
            }

            Map<String, Object> lcfg = new LinkedHashMap<>();
            lcfg.put("nome", linha.getNome());
            lcfg.put("categoria", linha.getCategoria());
            lcfg.put("valor_minimo", param != null ? param.getValorMinimoOperacao().doubleValue() : 0.0);
            lcfg.put("valor_maximo", param != null ? param.getValorMaximoOperacao().doubleValue() : null);
            lcfg.put("prazo_minimo", param != null ? param.getPrazoMinimoMeses() : 1);
            lcfg.put("prazo_maximo", param != null ? param.getPrazoMaximoMeses() : null);
            lcfg.put("carencia_minima", param != null ? param.getCarenciaMinimaMeses() : 0);
            lcfg.put("carencia_maxima", param != null ? param.getCarenciaMaximaMeses() : null);
            lcfg.put("taxa_minima", param != null ? param.getTaxaJurosMinima().doubleValue() : 0.0);
            lcfg.put("taxa_maxima", param != null && param.getTaxaJurosMaxima() != null ? param.getTaxaJurosMaxima().doubleValue() : null);
            lcfg.put("sistemas_amortizacao", sistemasList);
            lcfg.put("sistemas_exigem_indexador", List.of("SAC_POS", "SPV"));
            lcfg.put("indexador", idxInfo);
            lcfg.put("documentos", docsList);
            config.put(String.valueOf(linha.getId()), lcfg);
        }

        String configJson = "{}";
        try {
            configJson = objectMapper.writeValueAsString(config);
        } catch (Exception ignored) {
        }

        model.addAttribute("linhasCredito", linhas);
        model.addAttribute("linhasConfigJson", configJson);
        model.addAttribute("sistemasChoices", SISTEMAS_CHOICES);
        model.addAttribute("tiposGarantiaChoices", TIPOS_GARANTIA_CHOICES);
        model.addAttribute("formData", formData);
    }

    private Map<String, String> extrairFormData(HttpServletRequest request) {
        Map<String, String> map = new HashMap<>();
        request.getParameterMap().forEach((k, v) -> {
            if (v != null && v.length > 0) map.put(k, v[0]);
        });
        return map;
    }

    private Long parseLong(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Long.parseLong(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim()); } catch (Exception e) { return null; }
    }
}
