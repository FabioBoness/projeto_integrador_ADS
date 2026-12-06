package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.dto.*;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.exception.ResourceNotFoundException;
import com.unoesc.analisecredito.repository.AnaliseRepository;
import com.unoesc.analisecredito.repository.DocumentoPropostaRepository;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import com.unoesc.analisecredito.repository.VotoAnaliseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo CRUD completo de {@link PropostaCredito},
 * integração com o {@link MotorDecisaoCreditoService} e simulações financeiras.
 */
@Service
public class PropostaCreditoService {

    private final PropostaCreditoRepository propostaRepository;
    private final ClienteService clienteService;
    private final LinhaCreditoService linhaCreditoService;
    private final MotorDecisaoCreditoService motorDecisaoService;
    private final CalculadoraFinanceiraService calculadoraFinanceiraService;
    private final AnaliseRepository analiseRepository;
    private final VotoAnaliseRepository votoRepository;
    private final DocumentoPropostaRepository documentoRepository;

    public PropostaCreditoService(
            PropostaCreditoRepository propostaRepository,
            ClienteService clienteService,
            LinhaCreditoService linhaCreditoService,
            MotorDecisaoCreditoService motorDecisaoService,
            CalculadoraFinanceiraService calculadoraFinanceiraService,
            AnaliseRepository analiseRepository,
            VotoAnaliseRepository votoRepository,
            DocumentoPropostaRepository documentoRepository) {
        this.propostaRepository = propostaRepository;
        this.clienteService = clienteService;
        this.linhaCreditoService = linhaCreditoService;
        this.motorDecisaoService = motorDecisaoService;
        this.calculadoraFinanceiraService = calculadoraFinanceiraService;
        this.analiseRepository = analiseRepository;
        this.votoRepository = votoRepository;
        this.documentoRepository = documentoRepository;
    }

    @Transactional(readOnly = true)
    public List<PropostaCreditoResponseDTO> listarTodas(StatusProposta status, Long clienteId) {
        List<PropostaCredito> propostas;
        if (clienteId != null) {
            propostas = propostaRepository.findByClienteIdOrderByDataCadastroDesc(clienteId);
        } else if (status != null) {
            propostas = propostaRepository.findByStatusOrderByDataCadastroDesc(status);
        } else {
            propostas = propostaRepository.findAllByOrderByDataCadastroDesc();
        }
        return propostas.stream()
            .map(PropostaCreditoResponseDTO::fromEntity)
            .toList();
    }

    @Transactional(readOnly = true)
    public PropostaCreditoResponseDTO buscarPorId(Long id) {
        return PropostaCreditoResponseDTO.fromEntity(buscarEntidadePorId(id));
    }

    @Transactional
    public PropostaCreditoResponseDTO criar(PropostaCreditoRequestDTO dto) {
        Cliente cliente = clienteService.buscarEntidadePorId(dto.clienteId());
        LinhaCredito linha = linhaCreditoService.buscarEntidadePorId(dto.linhaCreditoId());

        validarEnquadramentoLinha(dto, linha);

        PropostaCredito proposta = new PropostaCredito();
        proposta.setNumeroProposta(gerarNumeroProposta());
        proposta.setStatus(StatusProposta.EM_ANALISE);
        aplicarDadosECalcularRisco(proposta, dto, cliente, linha);

        PropostaCredito salva = propostaRepository.save(proposta);
        return PropostaCreditoResponseDTO.fromEntity(salva);
    }

    @Transactional
    public PropostaCreditoResponseDTO atualizar(Long id, PropostaCreditoRequestDTO dto) {
        PropostaCredito proposta = buscarEntidadePorId(id);
        Cliente cliente = clienteService.buscarEntidadePorId(dto.clienteId());
        LinhaCredito linha = linhaCreditoService.buscarEntidadePorId(dto.linhaCreditoId());

        validarEnquadramentoLinha(dto, linha);
        aplicarDadosECalcularRisco(proposta, dto, cliente, linha);

        PropostaCredito atualizada = propostaRepository.save(proposta);
        return PropostaCreditoResponseDTO.fromEntity(atualizada);
    }

    @Transactional
    public PropostaCreditoResponseDTO atualizarStatus(Long id, AtualizarStatusPropostaDTO dto) {
        PropostaCredito proposta = buscarEntidadePorId(id);
        proposta.setStatus(dto.status());

        if (dto.parecerAnalista() != null && !dto.parecerAnalista().isBlank()) {
            String parecerBase = proposta.getParecerTecnico() != null ? proposta.getParecerTecnico() : "";
            proposta.setParecerTecnico(
                parecerBase + " [Deliberação Manual: " + dto.parecerAnalista().trim() + "]"
            );
        }

        PropostaCredito atualizada = propostaRepository.save(proposta);
        return PropostaCreditoResponseDTO.fromEntity(atualizada);
    }

    @Transactional
    public void excluir(Long id) {
        PropostaCredito proposta = buscarEntidadePorId(id);
        votoRepository.deleteByPropostaId(id);
        documentoRepository.deleteByPropostaId(id);
        analiseRepository.deleteByPropostaId(id);
        propostaRepository.delete(proposta);
    }

    public SimulacaoFinanceiraResponseDTO simular(SimulacaoFinanceiraRequestDTO dto) {
        return calculadoraFinanceiraService.simular(
            dto.valorFinanciado(),
            dto.taxaJurosMensal(),
            dto.prazoMeses(),
            dto.sistemaAmortizacao()
        );
    }

    @Transactional(readOnly = true)
    public SimulacaoFinanceiraResponseDTO obterCronogramaDaProposta(Long id) {
        PropostaCredito proposta = buscarEntidadePorId(id);
        return calculadoraFinanceiraService.simular(
            proposta.getValorSolicitado(),
            proposta.getTaxaJurosMensal(),
            proposta.getPrazoMeses(),
            proposta.getSistemaAmortizacao()
        );
    }

    private PropostaCredito buscarEntidadePorId(Long id) {
        return propostaRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Proposta de crédito não encontrada com o ID: " + id));
    }

    private void validarEnquadramentoLinha(PropostaCreditoRequestDTO dto, LinhaCredito linha) {
        if (!Boolean.TRUE.equals(linha.getAtiva())) {
            throw new BusinessRuleException("A linha de crédito selecionada está inativa: " + linha.getNome());
        }
        if (dto.valorSolicitado().compareTo(linha.getValorMinimoOperacao()) < 0
                || dto.valorSolicitado().compareTo(linha.getValorMaximoOperacao()) > 0) {
            throw new BusinessRuleException(
                "Valor solicitado fora dos limites da linha ("
                    + linha.getValorMinimoOperacao() + " a " + linha.getValorMaximoOperacao() + ")."
            );
        }
        if (dto.prazoMeses() < linha.getPrazoMinimoMeses() || dto.prazoMeses() > linha.getPrazoMaximoMeses()) {
            throw new BusinessRuleException(
                "Prazo informado fora dos limites da linha ("
                    + linha.getPrazoMinimoMeses() + " a " + linha.getPrazoMaximoMeses() + " meses)."
            );
        }
        if (dto.taxaJurosMensal().compareTo(linha.getTaxaJurosMinima()) < 0
                || dto.taxaJurosMensal().compareTo(linha.getTaxaJurosMaxima()) > 0) {
            throw new BusinessRuleException(
                "Taxa de juros fora da faixa permitida pela linha ("
                    + linha.getTaxaJurosMinima() + "% a " + linha.getTaxaJurosMaxima() + "% a.m.)."
            );
        }
    }

    private void aplicarDadosECalcularRisco(
            PropostaCredito proposta,
            PropostaCreditoRequestDTO dto,
            Cliente cliente,
            LinhaCredito linha) {

        SistemaAmortizacao sistema = dto.sistemaAmortizacao() != null
            ? dto.sistemaAmortizacao()
            : linha.getSistemaAmortizacaoPadrao();

        BigDecimal valorGarantia = dto.valorGarantia() != null ? dto.valorGarantia() : BigDecimal.ZERO;

        proposta.setCliente(cliente);
        proposta.setLinhaCredito(linha);
        proposta.setValorSolicitado(dto.valorSolicitado());
        proposta.setTaxaJurosMensal(dto.taxaJurosMensal());
        proposta.setPrazoMeses(dto.prazoMeses());
        proposta.setSistemaAmortizacao(sistema);
        proposta.setValorGarantia(valorGarantia);
        proposta.setTipoGarantia(dto.tipoGarantia());
        proposta.setFinalidade(dto.finalidade());
        proposta.setObservacoes(dto.observacoes());

        // Executa o Motor de Decisão de Crédito automaticamente
        ResultadoAnaliseRiscoDTO resultado = motorDecisaoService.avaliar(
            cliente,
            linha,
            dto.valorSolicitado(),
            dto.taxaJurosMensal(),
            dto.prazoMeses(),
            sistema,
            valorGarantia
        );

        proposta.setPrestacaoInicial(resultado.prestacaoInicial());
        proposta.setTotalJuros(resultado.totalJuros());
        proposta.setValorTotalOperacao(resultado.valorTotalOperacao());
        proposta.setCapacidadePagamento(resultado.capacidadePagamento());
        proposta.setEndividamentoProjetado(resultado.endividamentoProjetado());
        proposta.setPerdaEsperadaEstimada(resultado.perdaEsperadaEstimada());
        proposta.setPontuacaoFinal(resultado.pontuacaoFinal());
        proposta.setClassificacaoRisco(resultado.classificacaoRisco());
        proposta.setRecomendacaoMotor(resultado.recomendacaoMotor());
        proposta.setParecerTecnico(resultado.parecerTecnico());
    }

    private String gerarNumeroProposta() {
        String sufixo = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "PROP-" + LocalDate.now().getYear() + "-" + sufixo;
    }
}
