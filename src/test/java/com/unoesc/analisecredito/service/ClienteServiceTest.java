package com.unoesc.analisecredito.service;

import com.unoesc.analisecredito.domain.entity.Cliente;
import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import com.unoesc.analisecredito.dto.ClienteRequestDTO;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.repository.ClienteRepository;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Testes unitários com Mockito para regras de negócio do {@link ClienteService}.
 */
@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private PropostaCreditoRepository propostaCreditoRepository;

    @InjectMocks
    private ClienteService clienteService;

    @Test
    @DisplayName("Deve impedir cadastro de cliente com CPF/CNPJ duplicado")
    void deveImpedirCadastroDeCpfCnpjDuplicado() {
        ClienteRequestDTO request = new ClienteRequestDTO(
            "Empresa Teste",
            "11.222.333/0001-44",
            TipoPessoa.PJ,
            "contato@teste.com",
            "(49) 99999-0000",
            new BigDecimal("20000.00"),
            new BigDecimal("8000.00"),
            700,
            BigDecimal.ZERO,
            new BigDecimal("100000.00"),
            24,
            false,
            false
        );

        when(clienteRepository.existsByCpfCnpj("11.222.333/0001-44")).thenReturn(true);

        assertThatThrownBy(() -> clienteService.criar(request))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Já existe um cliente cadastrado");
    }

    @Test
    @DisplayName("Deve impedir exclusão de cliente que possua propostas vinculadas")
    void deveImpedirExclusaoDeClienteComPropostas() {
        Cliente cliente = new Cliente();
        cliente.setId(1L);
        cliente.setNome("Cliente Vinculado");

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(propostaCreditoRepository.existsByClienteId(1L)).thenReturn(true);

        assertThatThrownBy(() -> clienteService.excluir(1L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("propostas de crédito vinculadas");
    }
}
