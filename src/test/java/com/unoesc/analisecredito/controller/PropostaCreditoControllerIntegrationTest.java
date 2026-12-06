package com.unoesc.analisecredito.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import com.unoesc.analisecredito.dto.AtualizarStatusPropostaDTO;
import com.unoesc.analisecredito.dto.ClienteRequestDTO;
import com.unoesc.analisecredito.dto.LinhaCreditoRequestDTO;
import com.unoesc.analisecredito.dto.PropostaCreditoRequestDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Teste de integração completo validando todas as operações de CRUD
 * (Criar, Ler, Atualizar e Excluir) e a geração da especificação OpenAPI/Swagger.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PropostaCreditoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Deve executar fluxo CRUD completo de Cliente, Linha de Crédito e Proposta")
    void deveExecutarFluxoCrudCompleto() throws Exception {
        // 1. CREATE Cliente
        ClienteRequestDTO clienteReq = new ClienteRequestDTO(
            "João da Silva",
            "321.654.987-00",
            TipoPessoa.PF,
            "joao.silva@email.com",
            "(49) 98877-6655",
            new BigDecimal("18000.00"),
            new BigDecimal("6000.00"),
            790,
            new BigDecimal("1200.00"),
            new BigDecimal("350000.00"),
            48,
            false,
            false
        );

        MvcResult clienteRes = mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(clienteReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.nome").value("João da Silva"))
            .andReturn();

        Long clienteId = extractId(clienteRes);

        // 2. CREATE Linha de Crédito
        LinhaCreditoRequestDTO linhaReq = new LinhaCreditoRequestDTO(
            "Crédito Pessoal Integrado",
            "Pessoal",
            "Linha para teste de integração",
            new BigDecimal("1.20"),
            new BigDecimal("3.50"),
            6,
            48,
            new BigDecimal("1000.00"),
            new BigDecimal("200000.00"),
            500,
            new BigDecimal("40.00"),
            SistemaAmortizacao.PRICE,
            true
        );

        MvcResult linhaRes = mockMvc.perform(post("/api/linhas-credito")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(linhaReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.nome").value("Crédito Pessoal Integrado"))
            .andReturn();

        Long linhaId = extractId(linhaRes);

        // 3. CREATE Proposta de Crédito
        PropostaCreditoRequestDTO propostaReq = new PropostaCreditoRequestDTO(
            clienteId,
            linhaId,
            new BigDecimal("40000.00"),
            new BigDecimal("1.75"),
            24,
            SistemaAmortizacao.PRICE,
            new BigDecimal("50000.00"),
            "Alienação Fiduciária",
            "Reforma residencial",
            "Teste de integração CRUD"
        );

        MvcResult propostaRes = mockMvc.perform(post("/api/propostas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(propostaReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.numeroProposta", startsWith("PROP-")))
            .andExpect(jsonPath("$.classificacaoRisco").value("A"))
            .andExpect(jsonPath("$.prestacaoInicial").isNumber())
            .andReturn();

        Long propostaId = extractId(propostaRes);

        // 4. READ Proposta por ID e listagem
        mockMvc.perform(get("/api/propostas/{id}", propostaId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.clienteNome").value("João da Silva"))
            .andExpect(jsonPath("$.linhaCreditoNome").value("Crédito Pessoal Integrado"));

        mockMvc.perform(get("/api/propostas"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // 5. UPDATE Proposta (alterando valor e sistema para SAC)
        PropostaCreditoRequestDTO propostaUpdate = new PropostaCreditoRequestDTO(
            clienteId,
            linhaId,
            new BigDecimal("50000.00"),
            new BigDecimal("1.80"),
            36,
            SistemaAmortizacao.SAC,
            new BigDecimal("65000.00"),
            "Alienação Fiduciária",
            "Reforma residencial ampliada",
            "Atualização via PUT"
        );

        mockMvc.perform(put("/api/propostas/{id}", propostaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(propostaUpdate)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sistemaAmortizacao").value("SAC"))
            .andExpect(jsonPath("$.prazoMeses").value(36));

        // 6. PATCH Status da Proposta
        AtualizarStatusPropostaDTO statusReq = new AtualizarStatusPropostaDTO(
            StatusProposta.APROVADO,
            "Aprovado após validação documental."
        );

        mockMvc.perform(patch("/api/propostas/{id}/status", propostaId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(statusReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APROVADO"));

        // 7. DELETE Proposta, Linha de Crédito e Cliente
        mockMvc.perform(delete("/api/propostas/{id}", propostaId))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/propostas/{id}", propostaId))
            .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/linhas-credito/{id}", linhaId))
            .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/clientes/{id}", clienteId))
            .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Deve expor a documentação OpenAPI/Swagger em /v3/api-docs")
    void deveExporDocumentacaoOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("Sistema de Análise e Risco de Crédito API"))
            .andExpect(jsonPath("$.paths['/api/clientes']").exists())
            .andExpect(jsonPath("$.paths['/api/linhas-credito']").exists())
            .andExpect(jsonPath("$.paths['/api/propostas']").exists());
    }

    private Long extractId(MvcResult result) throws Exception {
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
