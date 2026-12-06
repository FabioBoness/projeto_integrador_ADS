package com.unoesc.analisecredito.controller.web;

import com.unoesc.analisecredito.config.AuthInterceptor;
import com.unoesc.analisecredito.domain.entity.*;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.repository.*;
import com.unoesc.analisecredito.service.FormatUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Controlador web do módulo Gerenciamento de Parâmetros ({@code /parametros}):
 * Linhas de Crédito, Critérios de Análise (pesos), Políticas de Risco &amp; Alçadas,
 * Taxas e Índices de Mercado e Regras de Documentação.
 */
@Controller
public class ParametrosWebController {

    private static final List<Map.Entry<String, String>> SISTEMAS_CHOICES = List.of(
        Map.entry("SAC_PRE", "SAC Pré-fixado"),
        Map.entry("SAC_POS", "SAC Pós-fixado"),
        Map.entry("PRICE", "Price"),
        Map.entry("SPV", "SPV")
    );

    private static final List<Map.Entry<String, String>> SENTIDO_CHOICES = List.of(
        Map.entry("POSITIVO", "Positivo (Maior é melhor)"),
        Map.entry("NEGATIVO", "Negativo (Menor é melhor)")
    );

    private static final List<Map.Entry<Integer, String>> NIVEIS_CHOICES = List.of(
        Map.entry(1, "Nível 1 - Analista de Crédito"),
        Map.entry(2, "Níveis 1 e 2 - Gestor de Alçada / Gerente"),
        Map.entry(3, "Níveis 1, 2 e 3 - Comitê Regional / Superintendente"),
        Map.entry(4, "Níveis 1, 2, 3 e 4 - Diretoria Executiva / Conselho")
    );

    private static final List<Map.Entry<String, String>> RISCO_CHOICES = List.of(
        Map.entry("A", "A - Risco Baixo"),
        Map.entry("B", "B - Risco Moderado"),
        Map.entry("C", "C - Risco Alto"),
        Map.entry("D", "D - Risco Crítico")
    );

    private static final List<Map.Entry<String, String>> GARANTIA_CHOICES = List.of(
        Map.entry("SEM_GARANTIA", "Sem Garantia"),
        Map.entry("Aval / Fiança", "Aval / Fiança Solidária"),
        Map.entry("Alienação Fiduciária", "Alienação Fiduciária (Real)"),
        Map.entry("Hipoteca", "Hipoteca Imobiliária (Real)"),
        Map.entry("Penhor agrícola", "Penhor Agrícola / Mercantil (Real)"),
        Map.entry("Aplicação Financeira", "Aplicação Financeira / Cessão (Real)")
    );

    private static final List<Map.Entry<String, String>> CATEGORIA_DOC_CHOICES = List.of(
        Map.entry("Cadastral", "Cadastral"),
        Map.entry("Financeiro", "Financeiro"),
        Map.entry("Fiscal", "Fiscal"),
        Map.entry("Garantia Real", "Garantia Real"),
        Map.entry("Técnico", "Técnico / Projeto"),
        Map.entry("Jurídico", "Jurídico / Certidões"),
        Map.entry("Outros", "Outros")
    );

    public record IndicadorPadrao(String codigo, String nome, String sentidoPadrao, BigDecimal pesoPadrao) {}

    private static final List<IndicadorPadrao> INDICADORES_PADRAO = List.of(
        new IndicadorPadrao("score", "Histórico de Crédito (Score Serasa/SCR)", "POSITIVO", new BigDecimal("0.25")),
        new IndicadorPadrao("capacidade_pagamento", "Capacidade de Pagamento Líquida", "POSITIVO", new BigDecimal("0.25")),
        new IndicadorPadrao("endividamento", "Índice de Endividamento Projetado", "NEGATIVO", new BigDecimal("0.20")),
        new IndicadorPadrao("garantias", "Garantias Oferecidas (Cobertura do Saldo)", "POSITIVO", new BigDecimal("0.15")),
        new IndicadorPadrao("tempo_relacionamento", "Tempo de Atividade / Relacionamento", "POSITIVO", new BigDecimal("0.15"))
    );

    public record PesoItemView(String codigo, String nome, BigDecimal pesoPercentual, BigDecimal pesoPadraoPercentual, String sentido, String sentidoPadrao, boolean ativo) {}
    public record DocItemView(TipoDocumento documento, String exigencia, String validade) {}

    private final LinhaCreditoRepository linhaRepository;
    private final ParametroCreditoRepository parametroRepository;
    private final PesoIndicadorRepository pesoRepository;
    private final RegraAlcadaRepository regraAlcadaRepository;
    private final TaxaMercadoRepository taxaRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final RegraDocumentacaoLinhaRepository regraDocRepository;

    public ParametrosWebController(
            LinhaCreditoRepository linhaRepository,
            ParametroCreditoRepository parametroRepository,
            PesoIndicadorRepository pesoRepository,
            RegraAlcadaRepository regraAlcadaRepository,
            TaxaMercadoRepository taxaRepository,
            TipoDocumentoRepository tipoDocumentoRepository,
            RegraDocumentacaoLinhaRepository regraDocRepository) {
        this.linhaRepository = linhaRepository;
        this.parametroRepository = parametroRepository;
        this.pesoRepository = pesoRepository;
        this.regraAlcadaRepository = regraAlcadaRepository;
        this.taxaRepository = taxaRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.regraDocRepository = regraDocRepository;
    }

    @GetMapping({"/parametros", "/parametros/"})
    public String parametrosView(
            @RequestParam(name = "linha_id", required = false) Long linhaId,
            @RequestParam(name = "regra_id", required = false) Long regraId,
            HttpServletRequest request,
            Model model,
            RedirectAttributes ra) {
        Usuario user = (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
        if (!user.possuiPermissao("pode_gerenciar_parametros")) {
            ra.addFlashAttribute("msgError", "Acesso não autorizado ao Gerenciamento de Parâmetros.");
            return "redirect:/";
        }

        List<LinhaCredito> linhas = linhaRepository.findAllByOrderByNomeAsc();
        Map<Long, ParametroCredito> paramsPorLinha = new HashMap<>();
        for (ParametroCredito p : parametroRepository.findByAtivoTrue()) {
            paramsPorLinha.putIfAbsent(p.getLinhaCredito().getId(), p);
        }

        LinhaCredito linhaSelecionada = linhaId != null
            ? linhas.stream().filter(l -> l.getId().equals(linhaId)).findFirst().orElse(linhas.isEmpty() ? null : linhas.get(0))
            : (linhas.isEmpty() ? null : linhas.get(0));

        ParametroCredito parametroAtivo = linhaSelecionada != null ? paramsPorLinha.get(linhaSelecionada.getId()) : null;
        List<PesoItemView> pesosConfig = new ArrayList<>();
        BigDecimal pesosTotal = BigDecimal.ZERO;
        boolean pesosPersonalizados = false;
        List<RegraAlcada> regras = List.of();
        RegraAlcada regraSelecionada = null;

        if (linhaSelecionada != null) {
            Map<String, PesoIndicador> pesosMap = new HashMap<>();
            if (parametroAtivo != null) {
                List<PesoIndicador> listaPesos = pesoRepository.findByParametroId(parametroAtivo.getId());
                pesosPersonalizados = !listaPesos.isEmpty();
                for (PesoIndicador p : listaPesos) pesosMap.put(p.getIndicador().toLowerCase(Locale.ROOT), p);
            }
            for (IndicadorPadrao item : INDICADORES_PADRAO) {
                PesoIndicador po = pesosMap.get(item.codigo());
                BigDecimal perc = po != null
                    ? po.getPeso().multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP)
                    : item.pesoPadrao().multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
                String sentido = po != null ? po.getSentido() : item.sentidoPadrao();
                boolean ativo = po == null || Boolean.TRUE.equals(po.getAtivo());
                if (ativo) pesosTotal = pesosTotal.add(perc);
                pesosConfig.add(new PesoItemView(
                    item.codigo(), item.nome(), perc,
                    item.pesoPadrao().multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP),
                    sentido, item.sentidoPadrao(), ativo
                ));
            }
            regras = regraAlcadaRepository.findByLinhaCreditoIdOrderByNiveisExigidosAscValorMinimoAsc(linhaSelecionada.getId());
            if (regraId != null) {
                regraSelecionada = regras.stream().filter(r -> r.getId().equals(regraId)).findFirst().orElse(null);
            }
        }

        List<TaxaMercado> taxas = taxaRepository.findAllByOrderByNomeAsc();
        List<TipoDocumento> tiposDoc = tipoDocumentoRepository.findByAtivoTrueOrderByNomeAsc();
        List<DocItemView> docConfig = new ArrayList<>();
        int docsObrig = 0;
        int docsOpc = 0;
        if (linhaSelecionada != null) {
            Map<Long, RegraDocumentacaoLinha> regrasDocMap = new HashMap<>();
            for (RegraDocumentacaoLinha r : regraDocRepository.findByLinhaCreditoIdOrderByObrigatoriedadeAscTipoDocumentoNomeAsc(linhaSelecionada.getId())) {
                regrasDocMap.put(r.getTipoDocumento().getId(), r);
            }
            for (TipoDocumento td : tiposDoc) {
                RegraDocumentacaoLinha rd = regrasDocMap.get(td.getId());
                String ex = rd != null ? rd.getObrigatoriedade() : "NAO_EXIGIDO";
                String val = (rd != null && rd.getValidadeRecomendada() != null && !rd.getValidadeRecomendada().isBlank())
                    ? rd.getValidadeRecomendada() : td.getValidadeRecomendada();
                if ("OBRIGATORIO".equals(ex)) docsObrig++;
                else if ("OPCIONAL".equals(ex)) docsOpc++;
                docConfig.add(new DocItemView(td, ex, val != null ? val : ""));
            }
        }

        model.addAttribute("linhas", linhas);
        model.addAttribute("paramsPorLinha", paramsPorLinha);
        model.addAttribute("linhaSelecionada", linhaSelecionada);
        model.addAttribute("parametroAtivo", parametroAtivo);
        model.addAttribute("pesosConfig", pesosConfig);
        model.addAttribute("pesosTotalPercentual", pesosTotal);
        model.addAttribute("pesosPersonalizados", pesosPersonalizados);
        model.addAttribute("regras", regras);
        model.addAttribute("regraSelecionada", regraSelecionada);
        model.addAttribute("taxas", taxas);
        model.addAttribute("tiposDocumento", tiposDoc);
        model.addAttribute("documentacaoConfig", docConfig);
        model.addAttribute("docsObrigatoriosCount", docsObrig);
        model.addAttribute("docsOpcionaisCount", docsOpc);
        model.addAttribute("sistemasChoices", SISTEMAS_CHOICES);
        model.addAttribute("sentidoChoices", SENTIDO_CHOICES);
        model.addAttribute("niveisChoices", NIVEIS_CHOICES);
        model.addAttribute("riscoChoices", RISCO_CHOICES);
        model.addAttribute("garantiaChoices", GARANTIA_CHOICES);
        model.addAttribute("categoriaDocChoices", CATEGORIA_DOC_CHOICES);
        return "parametros/parametros";
    }

    @PostMapping({"/parametros/linha/salvar", "/parametros/linha/salvar/"})
    @Transactional
    public String salvarLinha(HttpServletRequest request, RedirectAttributes ra) {
        String linhaIdStr = param(request, "linha_id");
        String redirect = !linhaIdStr.isEmpty() ? "redirect:/parametros?linha_id=" + linhaIdStr + "#linhas" : "redirect:/parametros#linhas";

        String nome = param(request, "nome");
        if (nome.isEmpty()) {
            ra.addFlashAttribute("msgError", "O nome da linha de crédito é obrigatório.");
            return redirect;
        }
        String categoria = param(request, "categoria").isEmpty() ? "Empresarial" : param(request, "categoria");
        String descricao = param(request, "descricao");
        boolean ativa = "on".equals(request.getParameter("ativa"));

        int prazoMin = FormatUtils.parseInt(param(request, "prazo_minimo_meses"), 1);
        int prazoMax = FormatUtils.parseInt(param(request, "prazo_maximo_meses"), 60);
        int carenciaMin = FormatUtils.parseInt(param(request, "carencia_minima_meses"), 0);
        int carenciaMax = FormatUtils.parseInt(param(request, "carencia_maxima_meses"), 0);
        BigDecimal taxaMin = FormatUtils.parseDecimal(param(request, "taxa_juros_minima"), new BigDecimal("1.50"));
        BigDecimal taxaMax = FormatUtils.parseDecimal(param(request, "taxa_juros_maxima"), null);
        BigDecimal valMin = FormatUtils.parseDecimal(param(request, "valor_minimo"), new BigDecimal("1000"));
        BigDecimal valMax = FormatUtils.parseDecimal(param(request, "valor_maximo"), new BigDecimal("5000000"));

        String[] sistemasArr = request.getParameterValues("sistemas_amortizacao");
        List<String> sistemas = sistemasArr != null ? Arrays.asList(sistemasArr) : List.of();
        boolean exigeIdx = sistemas.contains("SAC_POS") || sistemas.contains("SPV");
        TaxaMercado indexador = null;
        if (exigeIdx) {
            String idxStr = param(request, "indexador_id");
            if (idxStr.isEmpty()) {
                ra.addFlashAttribute("msgError", "O Indexador de Referência é obrigatório quando selecionado SAC Pós-fixado ou SPV.");
                return redirect;
            }
            indexador = taxaRepository.findById(Long.parseLong(idxStr)).orElse(null);
        }

        if (valMin.compareTo(BigDecimal.ZERO) < 0 || valMax.compareTo(valMin) < 0) {
            ra.addFlashAttribute("msgError", "Faixa de valor inválida.");
            return redirect;
        }
        if (prazoMin < 1 || prazoMax < prazoMin) {
            ra.addFlashAttribute("msgError", "Faixa de prazo inválida.");
            return redirect;
        }
        if (carenciaMin < 0 || carenciaMax < carenciaMin) {
            ra.addFlashAttribute("msgError", "Faixa de carência inválida.");
            return redirect;
        }
        if (taxaMax != null && taxaMax.compareTo(taxaMin) < 0) {
            ra.addFlashAttribute("msgError", "A taxa máxima não pode ser menor que a taxa mínima.");
            return redirect;
        }

        LinhaCredito linha;
        if (!linhaIdStr.isEmpty()) {
            Long id = Long.parseLong(linhaIdStr);
            linha = linhaRepository.findById(id).orElseThrow();
            if (linhaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
                ra.addFlashAttribute("msgError", "Já existe outra linha de crédito com o nome '" + nome + "'.");
                return redirect;
            }
        } else {
            if (linhaRepository.existsByNomeIgnoreCase(nome)) {
                ra.addFlashAttribute("msgError", "Já existe uma linha de crédito com o nome '" + nome + "'.");
                return redirect;
            }
            linha = new LinhaCredito();
        }
        linha.setNome(nome);
        linha.setCategoria(categoria);
        linha.setDescricao(descricao);
        linha.setAtiva(ativa);
        linha.setTaxaJurosMinima(taxaMin);
        linha.setTaxaJurosMaxima(taxaMax != null ? taxaMax : taxaMin.add(new BigDecimal("3.00")));
        linha.setPrazoMinimoMeses(prazoMin);
        linha.setPrazoMaximoMeses(prazoMax);
        linha.setValorMinimoOperacao(valMin);
        linha.setValorMaximoOperacao(valMax);
        linha.setSistemaAmortizacaoPadrao(!sistemas.isEmpty() ? SistemaAmortizacao.fromCode(sistemas.get(0)) : SistemaAmortizacao.PRICE);
        linha = linhaRepository.save(linha);

        ParametroCredito p = parametroRepository.findFirstByLinhaCreditoIdAndAtivoTrue(linha.getId()).orElseGet(ParametroCredito::new);
        p.setLinhaCredito(linha);
        p.setTaxaJurosMinima(taxaMin);
        p.setTaxaJurosMaxima(taxaMax);
        p.setPrazoMinimoMeses(prazoMin);
        p.setPrazoMaximoMeses(prazoMax);
        p.setCarenciaMinimaMeses(carenciaMin);
        p.setCarenciaMaximaMeses(carenciaMax);
        p.setValorMinimoOperacao(valMin);
        p.setValorMaximoOperacao(valMax);
        p.setSistemasList(sistemas);
        p.setIndexador(indexador);
        p.setAtivo(true);
        parametroRepository.save(p);

        ra.addFlashAttribute("msgSuccess", "Linha de crédito '" + linha.getNome() + "' salva com sucesso!");
        return "redirect:/parametros?linha_id=" + linha.getId() + "#linhas";
    }

    @PostMapping({"/parametros/pesos/salvar", "/parametros/pesos/salvar/"})
    @Transactional
    public String salvarPesos(HttpServletRequest request, RedirectAttributes ra) {
        String linhaIdStr = param(request, "linha_id");
        if (linhaIdStr.isEmpty()) return "redirect:/parametros#criterios";
        Long linhaId = Long.parseLong(linhaIdStr);
        LinhaCredito linha = linhaRepository.findById(linhaId).orElseThrow();
        String redirect = "redirect:/parametros?linha_id=" + linhaId + "#criterios";

        BigDecimal soma = BigDecimal.ZERO;
        List<PesoIndicador> paraSalvar = new ArrayList<>();
        ParametroCredito paramCredito = parametroRepository.findFirstByLinhaCreditoIdAndAtivoTrue(linhaId).orElseGet(() -> {
            ParametroCredito np = new ParametroCredito();
            np.setLinhaCredito(linha);
            return parametroRepository.save(np);
        });

        for (IndicadorPadrao ind : INDICADORES_PADRAO) {
            boolean ativo = "on".equals(request.getParameter("ativo_" + ind.codigo()));
            String sentido = param(request, "sentido_" + ind.codigo());
            if (!"POSITIVO".equals(sentido) && !"NEGATIVO".equals(sentido)) sentido = ind.sentidoPadrao();
            BigDecimal pesoPerc = BigDecimal.ZERO;
            if (ativo) {
                pesoPerc = FormatUtils.parseDecimal(param(request, "peso_" + ind.codigo()), null);
                if (pesoPerc == null || pesoPerc.compareTo(BigDecimal.ZERO) < 0 || pesoPerc.compareTo(new BigDecimal("100")) > 0) {
                    ra.addFlashAttribute("msgError", "Informe um peso válido entre 0% e 100% para '" + ind.nome() + "'.");
                    return redirect;
                }
                pesoPerc = pesoPerc.setScale(2, RoundingMode.HALF_UP);
                soma = soma.add(pesoPerc);
            }
            PesoIndicador pi = pesoRepository.findByParametroIdAndIndicador(paramCredito.getId(), ind.codigo()).orElseGet(PesoIndicador::new);
            pi.setParametro(paramCredito);
            pi.setIndicador(ind.codigo());
            pi.setPeso(pesoPerc.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
            pi.setSentido(sentido);
            pi.setAtivo(ativo);
            paraSalvar.add(pi);
        }

        if (soma.compareTo(new BigDecimal("100.00")) != 0) {
            ra.addFlashAttribute("msgError", "A soma dos pesos dos indicadores ativos deve ser exatamente 100% (soma atual: " + soma + "%).");
            return redirect;
        }

        pesoRepository.saveAll(paraSalvar);
        ra.addFlashAttribute("msgSuccess", "Pesos dos indicadores da linha '" + linha.getNome() + "' atualizados com sucesso!");
        return redirect;
    }

    @PostMapping({"/parametros/alcada/salvar", "/parametros/alcada/salvar/"})
    @Transactional
    public String salvarAlcada(HttpServletRequest request, RedirectAttributes ra) {
        String linhaIdStr = param(request, "linha_id");
        if (linhaIdStr.isEmpty()) return "redirect:/parametros#politicas";
        Long linhaId = Long.parseLong(linhaIdStr);
        LinhaCredito linha = linhaRepository.findById(linhaId).orElseThrow();
        String regraIdStr = param(request, "regra_id");
        String redirect = "redirect:/parametros?linha_id=" + linhaId + "#politicas";

        int niveis = FormatUtils.parseInt(param(request, "niveis_exigidos"), 1);
        BigDecimal vMin = FormatUtils.parseDecimal(param(request, "valor_minimo"), BigDecimal.ZERO);
        BigDecimal vMax = FormatUtils.parseDecimal(param(request, "valor_maximo"), null);
        BigDecimal eMin = FormatUtils.parseDecimal(param(request, "endividamento_minimo"), null);
        BigDecimal eMax = FormatUtils.parseDecimal(param(request, "endividamento_maximo"), null);
        BigDecimal cMin = FormatUtils.parseDecimal(param(request, "cobertura_garantia_minima"), null);
        BigDecimal cMax = FormatUtils.parseDecimal(param(request, "cobertura_garantia_maxima"), null);

        if (vMax != null && vMax.compareTo(vMin) < 0) {
            ra.addFlashAttribute("msgError", "Faixa de valor inválida.");
            return redirect;
        }

        String[] riscosArr = request.getParameterValues("riscos_proponente");
        String[] tiposArr = request.getParameterValues("tipos_garantia");

        RegraAlcada r = !regraIdStr.isEmpty()
            ? regraAlcadaRepository.findById(Long.parseLong(regraIdStr)).orElseGet(RegraAlcada::new)
            : new RegraAlcada();
        r.setLinhaCredito(linha);
        r.setDescricao(param(request, "descricao"));
        r.setValorMinimo(vMin);
        r.setValorMaximo(vMax);
        r.setEndividamentoMinimo(eMin);
        r.setEndividamentoMaximo(eMax);
        r.setCoberturaGarantiaMinima(cMin);
        r.setCoberturaGarantiaMaxima(cMax);
        r.setRiscosList(riscosArr != null ? Arrays.asList(riscosArr) : List.of());
        r.setTiposGarantiaList(tiposArr != null ? Arrays.asList(tiposArr) : List.of());
        r.setNiveisExigidos(Math.max(1, Math.min(4, niveis)));
        r.setAtivo("on".equals(request.getParameter("ativo")));
        regraAlcadaRepository.save(r);

        ra.addFlashAttribute("msgSuccess", "Regra de alçada da linha '" + linha.getNome() + "' salva com sucesso!");
        return redirect;
    }

    @PostMapping({"/parametros/alcada/{id}/excluir", "/parametros/alcada/{id}/excluir/"})
    @Transactional
    public String excluirAlcada(@PathVariable Long id, RedirectAttributes ra) {
        RegraAlcada r = regraAlcadaRepository.findById(id).orElse(null);
        if (r == null) return "redirect:/parametros#politicas";
        Long linhaId = r.getLinhaCredito().getId();
        regraAlcadaRepository.delete(r);
        ra.addFlashAttribute("msgSuccess", "Regra de alçada removida com sucesso.");
        return "redirect:/parametros?linha_id=" + linhaId + "#politicas";
    }

    @PostMapping({"/parametros/documentacao/salvar", "/parametros/documentacao/salvar/"})
    @Transactional
    public String salvarDocumentacao(HttpServletRequest request, RedirectAttributes ra) {
        String linhaIdStr = param(request, "linha_id");
        if (linhaIdStr.isEmpty()) return "redirect:/parametros#documentacao";
        Long linhaId = Long.parseLong(linhaIdStr);
        LinhaCredito linha = linhaRepository.findById(linhaId).orElseThrow();

        for (TipoDocumento doc : tipoDocumentoRepository.findByAtivoTrueOrderByNomeAsc()) {
            String ex = param(request, "exigencia_" + doc.getId());
            String val = param(request, "validade_" + doc.getId());
            if ("OBRIGATORIO".equals(ex) || "OPCIONAL".equals(ex)) {
                RegraDocumentacaoLinha rd = regraDocRepository.findByLinhaCreditoIdAndTipoDocumentoId(linhaId, doc.getId())
                    .orElseGet(RegraDocumentacaoLinha::new);
                rd.setLinhaCredito(linha);
                rd.setTipoDocumento(doc);
                rd.setObrigatoriedade(ex);
                rd.setValidadeRecomendada(val);
                regraDocRepository.save(rd);
            } else {
                regraDocRepository.deleteByLinhaCreditoIdAndTipoDocumentoId(linhaId, doc.getId());
            }
        }
        ra.addFlashAttribute("msgSuccess", "Regras de documentação da linha '" + linha.getNome() + "' salvas com sucesso!");
        return "redirect:/parametros?linha_id=" + linhaId + "#documentacao";
    }

    @PostMapping({"/parametros/documentacao/tipo/salvar", "/parametros/documentacao/tipo/salvar/"})
    @Transactional
    public String salvarTipoDocumento(HttpServletRequest request, RedirectAttributes ra) {
        String linhaIdStr = param(request, "linha_id");
        String redirect = !linhaIdStr.isEmpty() ? "redirect:/parametros?linha_id=" + linhaIdStr + "#documentacao" : "redirect:/parametros#documentacao";
        String nome = param(request, "nome");
        if (nome.isEmpty()) {
            ra.addFlashAttribute("msgError", "Informe o nome do tipo de documento.");
            return redirect;
        }
        if (tipoDocumentoRepository.existsByNomeIgnoreCase(nome)) {
            ra.addFlashAttribute("msgError", "Já existe um tipo de documento cadastrado com o nome '" + nome + "'.");
            return redirect;
        }
        String categoria = param(request, "categoria").isEmpty() ? "Cadastral" : param(request, "categoria");
        String validade = param(request, "validade_recomendada");
        TipoDocumento td = tipoDocumentoRepository.save(new TipoDocumento(nome, categoria, validade));

        String aplicar = param(request, "aplicar_na_linha");
        if (!linhaIdStr.isEmpty() && ("OBRIGATORIO".equals(aplicar) || "OPCIONAL".equals(aplicar))) {
            LinhaCredito linha = linhaRepository.findById(Long.parseLong(linhaIdStr)).orElse(null);
            if (linha != null) {
                RegraDocumentacaoLinha rd = new RegraDocumentacaoLinha();
                rd.setLinhaCredito(linha);
                rd.setTipoDocumento(td);
                rd.setObrigatoriedade(aplicar);
                rd.setValidadeRecomendada(validade);
                regraDocRepository.save(rd);
            }
        }
        ra.addFlashAttribute("msgSuccess", "Tipo de documento '" + td.getNome() + "' cadastrado com sucesso!");
        return redirect;
    }

    @PostMapping({"/parametros/documentacao/tipo/{id}/excluir", "/parametros/documentacao/tipo/{id}/excluir/"})
    @Transactional
    public String excluirTipoDocumento(@PathVariable Long id, @RequestParam(name = "linha_id", defaultValue = "") String linhaId, RedirectAttributes ra) {
        TipoDocumento td = tipoDocumentoRepository.findById(id).orElse(null);
        if (td != null) {
            regraDocRepository.deleteByTipoDocumentoId(id);
            tipoDocumentoRepository.delete(td);
            ra.addFlashAttribute("msgSuccess", "Tipo de documento '" + td.getNome() + "' removido com sucesso.");
        }
        return !linhaId.isBlank() ? "redirect:/parametros?linha_id=" + linhaId + "#documentacao" : "redirect:/parametros#documentacao";
    }

    @PostMapping({"/parametros/taxa/salvar", "/parametros/taxa/salvar/"})
    @Transactional
    public String salvarTaxa(HttpServletRequest request, RedirectAttributes ra) {
        String nome = param(request, "nome");
        BigDecimal valor = FormatUtils.parseDecimal(param(request, "valor"), BigDecimal.ZERO);
        String periodicidade = param(request, "periodicidade").isEmpty() ? "a.a." : param(request, "periodicidade");

        TaxaMercado taxa = taxaRepository.findByNome(nome).orElseGet(TaxaMercado::new);
        taxa.setNome(nome);
        taxa.setValorAtual(valor);
        taxa.setPeriodicidade(periodicidade);
        if (taxa.getId() == null) {
            taxa.setTipo("Taxa de Mercado");
            taxa.setFonte("Banco Central do Brasil");
            taxa.setAtivo(true);
        }
        taxaRepository.save(taxa);
        ra.addFlashAttribute("msgSuccess", "Taxa " + taxa.getNome() + " atualizada para " + taxa.getValorAtual() + "% " + taxa.getPeriodicidade() + "!");
        return "redirect:/parametros#taxas";
    }

    private String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v != null ? v.trim() : "";
    }
}
