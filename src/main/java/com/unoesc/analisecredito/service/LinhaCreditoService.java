package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import com.unoesc.analisecredito.dto.LinhaCreditoRequestDTO;
import com.unoesc.analisecredito.dto.LinhaCreditoResponseDTO;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.exception.ResourceNotFoundException;
import com.unoesc.analisecredito.repository.LinhaCreditoRepository;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelas operações de CRUD e validações de {@link LinhaCredito}.
 */
@Service
public class LinhaCreditoService {

    private final LinhaCreditoRepository linhaCreditoRepository;
    private final PropostaCreditoRepository propostaCreditoRepository;

    public LinhaCreditoService(
            LinhaCreditoRepository linhaCreditoRepository,
            PropostaCreditoRepository propostaCreditoRepository) {
        this.linhaCreditoRepository = linhaCreditoRepository;
        this.propostaCreditoRepository = propostaCreditoRepository;
    }

    @Transactional(readOnly = true)
    public List<LinhaCreditoResponseDTO> listarTodas(Boolean apenasAtivas) {
        List<LinhaCredito> linhas = Boolean.TRUE.equals(apenasAtivas)
            ? linhaCreditoRepository.findByAtivaTrueOrderByNomeAsc()
            : linhaCreditoRepository.findAllByOrderByNomeAsc();

        return linhas.stream()
            .map(LinhaCreditoResponseDTO::fromEntity)
            .toList();
    }

    @Transactional(readOnly = true)
    public LinhaCreditoResponseDTO buscarPorId(Long id) {
        return LinhaCreditoResponseDTO.fromEntity(buscarEntidadePorId(id));
    }

    @Transactional
    public LinhaCreditoResponseDTO criar(LinhaCreditoRequestDTO dto) {
        validarLimites(dto);
        String nomeNormalizado = dto.nome().trim();

        if (linhaCreditoRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
            throw new BusinessRuleException("Já existe uma linha de crédito cadastrada com o nome: " + nomeNormalizado);
        }

        LinhaCredito linha = new LinhaCredito();
        aplicarDados(linha, dto, nomeNormalizado);
        LinhaCredito salva = linhaCreditoRepository.save(linha);
        return LinhaCreditoResponseDTO.fromEntity(salva);
    }

    @Transactional
    public LinhaCreditoResponseDTO atualizar(Long id, LinhaCreditoRequestDTO dto) {
        validarLimites(dto);
        LinhaCredito linha = buscarEntidadePorId(id);
        String nomeNormalizado = dto.nome().trim();

        if (linhaCreditoRepository.existsByNomeIgnoreCaseAndIdNot(nomeNormalizado, id)) {
            throw new BusinessRuleException("Outra linha de crédito já utiliza o nome: " + nomeNormalizado);
        }

        aplicarDados(linha, dto, nomeNormalizado);
        LinhaCredito atualizada = linhaCreditoRepository.save(linha);
        return LinhaCreditoResponseDTO.fromEntity(atualizada);
    }

    @Transactional
    public void excluir(Long id) {
        LinhaCredito linha = buscarEntidadePorId(id);
        if (propostaCreditoRepository.existsByLinhaCreditoId(id)) {
            throw new BusinessRuleException(
                "Não é possível excluir a linha de crédito pois existem propostas vinculadas a ela."
            );
        }
        linhaCreditoRepository.delete(linha);
    }

    public LinhaCredito buscarEntidadePorId(Long id) {
        return linhaCreditoRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Linha de crédito não encontrada com o ID: " + id));
    }

    private void validarLimites(LinhaCreditoRequestDTO dto) {
        if (dto.taxaJurosMinima().compareTo(dto.taxaJurosMaxima()) > 0) {
            throw new BusinessRuleException("A taxa de juros mínima não pode ser maior que a taxa máxima.");
        }
        if (dto.prazoMinimoMeses() > dto.prazoMaximoMeses()) {
            throw new BusinessRuleException("O prazo mínimo não pode ser maior que o prazo máximo.");
        }
        if (dto.valorMinimoOperacao().compareTo(dto.valorMaximoOperacao()) > 0) {
            throw new BusinessRuleException("O valor mínimo da operação não pode ser maior que o valor máximo.");
        }
    }

    private void aplicarDados(LinhaCredito linha, LinhaCreditoRequestDTO dto, String nomeNormalizado) {
        linha.setNome(nomeNormalizado);
        linha.setCategoria(dto.categoria().trim());
        linha.setDescricao(dto.descricao());
        linha.setTaxaJurosMinima(dto.taxaJurosMinima());
        linha.setTaxaJurosMaxima(dto.taxaJurosMaxima());
        linha.setPrazoMinimoMeses(dto.prazoMinimoMeses());
        linha.setPrazoMaximoMeses(dto.prazoMaximoMeses());
        linha.setValorMinimoOperacao(dto.valorMinimoOperacao());
        linha.setValorMaximoOperacao(dto.valorMaximoOperacao());
        linha.setScoreMinimo(dto.scoreMinimo());
        linha.setEndividamentoMaximoPercentual(dto.endividamentoMaximoPercentual());
        linha.setSistemaAmortizacaoPadrao(dto.sistemaAmortizacaoPadrao());
        linha.setAtiva(dto.ativa() == null || dto.ativa());
    }
}
