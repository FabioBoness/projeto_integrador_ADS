package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.dto.ClienteRequestDTO;
import com.unoesc.analisecredito.dto.ClienteResponseDTO;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.exception.ResourceNotFoundException;
import com.unoesc.analisecredito.repository.ClienteRepository;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelas operações de CRUD e regras de negócio de {@link Cliente}.
 */
@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final PropostaCreditoRepository propostaCreditoRepository;

    public ClienteService(
            ClienteRepository clienteRepository,
            PropostaCreditoRepository propostaCreditoRepository) {
        this.clienteRepository = clienteRepository;
        this.propostaCreditoRepository = propostaCreditoRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponseDTO> listarTodos(String nomeFiltro) {
        List<Cliente> clientes = (nomeFiltro != null && !nomeFiltro.isBlank())
            ? clienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(nomeFiltro.trim())
            : clienteRepository.findAllByOrderByNomeAsc();

        return clientes.stream()
            .map(ClienteResponseDTO::fromEntity)
            .toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponseDTO buscarPorId(Long id) {
        return ClienteResponseDTO.fromEntity(buscarEntidadePorId(id));
    }

    @Transactional
    public ClienteResponseDTO criar(ClienteRequestDTO dto) {
        String cpfCnpjNormalizado = dto.cpfCnpj().trim();
        if (clienteRepository.existsByCpfCnpj(cpfCnpjNormalizado)) {
            throw new BusinessRuleException("Já existe um cliente cadastrado com o CPF/CNPJ: " + cpfCnpjNormalizado);
        }

        Cliente cliente = new Cliente();
        aplicarDados(cliente, dto, cpfCnpjNormalizado);
        Cliente salvo = clienteRepository.save(cliente);
        return ClienteResponseDTO.fromEntity(salvo);
    }

    @Transactional
    public ClienteResponseDTO atualizar(Long id, ClienteRequestDTO dto) {
        Cliente cliente = buscarEntidadePorId(id);
        String cpfCnpjNormalizado = dto.cpfCnpj().trim();

        if (clienteRepository.existsByCpfCnpjAndIdNot(cpfCnpjNormalizado, id)) {
            throw new BusinessRuleException("Outro cliente já utiliza o CPF/CNPJ: " + cpfCnpjNormalizado);
        }

        aplicarDados(cliente, dto, cpfCnpjNormalizado);
        Cliente atualizado = clienteRepository.save(cliente);
        return ClienteResponseDTO.fromEntity(atualizado);
    }

    @Transactional
    public void excluir(Long id) {
        Cliente cliente = buscarEntidadePorId(id);
        if (propostaCreditoRepository.existsByClienteId(id)) {
            throw new BusinessRuleException(
                "Não é possível excluir o cliente pois existem propostas de crédito vinculadas a ele."
            );
        }
        clienteRepository.delete(cliente);
    }

    public Cliente buscarEntidadePorId(Long id) {
        return clienteRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado com o ID: " + id));
    }

    private void aplicarDados(Cliente cliente, ClienteRequestDTO dto, String cpfCnpjNormalizado) {
        cliente.setNome(dto.nome().trim());
        cliente.setCpfCnpj(cpfCnpjNormalizado);
        cliente.setTipoPessoa(dto.tipoPessoa());
        cliente.setEmail(dto.email() != null && !dto.email().isBlank() ? dto.email().trim() : null);
        cliente.setTelefone(dto.telefone() != null && !dto.telefone().isBlank() ? dto.telefone().trim() : null);
        cliente.setRendaMensal(dto.rendaMensal());
        cliente.setDespesaMensal(dto.despesaMensal());
        cliente.setScore(dto.score());
        cliente.setEndividamentoAtual(dto.endividamentoAtual());
        cliente.setPatrimonioTotal(dto.patrimonioTotal());
        cliente.setTempoAtividadeMeses(dto.tempoAtividadeMeses());
        cliente.setInadimplenciaInterna(Boolean.TRUE.equals(dto.inadimplenciaInterna()));
        cliente.setInadimplenciaMercado(Boolean.TRUE.equals(dto.inadimplenciaMercado()));
    }
}
