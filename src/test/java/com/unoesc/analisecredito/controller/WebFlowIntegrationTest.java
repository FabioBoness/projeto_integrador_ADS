package com.unoesc.analisecredito.controller;

import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.repository.PropostaCreditoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Teste de integração ponta a ponta do portal web Thymeleaf e carga inicial ({@code DataInitializer}),
 * garantindo que todas as telas do sistema original renderizem sem erros após autenticação.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "app.seed.enabled=true",
    "spring.datasource.url=jdbc:h2:mem:analise_credito_web_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
class WebFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PropostaCreditoRepository propostaRepository;

    @Test
    @DisplayName("Deve redirecionar para /login sem sessão e renderizar todos os módulos após autenticação")
    void deveRenderizarTodosOsModulosAposLogin() throws Exception {
        // Sem sessão -> redireciona para /login
        mockMvc.perform(get("/"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/login*"));

        // Tela de login carrega com sucesso
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Análise e Risco de Crédito")));

        // Login com usuário administrador padrão (admin / 123456)
        MvcResult loginResult = mockMvc.perform(post("/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/"))
            .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        // 1. Dashboard
        mockMvc.perform(get("/").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Propostas em análise")));

        // 2. Cadastro de Proposta
        mockMvc.perform(get("/propostas/novo").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Cadastro de Proposta")));

        // 3. Lista de Análises
        mockMvc.perform(get("/analises").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Análise de Proposta")));

        // 4. Detalhe da Análise (com 5 abas, simulação financeira, motor de risco e Melhor de 3)
        PropostaCredito primeira = propostaRepository.findAllByOrderByDataCadastroDesc().get(0);
        mockMvc.perform(get("/analises/{id}", primeira.getId()).session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Votação da Proposta (Melhor de 3)")));

        // 5. Histórico e exportação CSV
        mockMvc.perform(get("/historico").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Histórico de Análises e Propostas")));

        mockMvc.perform(get("/historico").param("export", "csv").session(session))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", containsString("historico_propostas_")));

        // 6. Gerenciamento de Parâmetros (5 sub-abas)
        mockMvc.perform(get("/parametros").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Gerenciamento de Parâmetros")));

        // 7. Configurações -> Agências
        mockMvc.perform(get("/instituicao").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Agências e Unidades")));

        // 8. Configurações -> Usuários
        mockMvc.perform(get("/usuarios").session(session))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Gestão de Usuários")));

        // 9. APIs de suporte e novos endpoints REST
        mockMvc.perform(get("/api/clientes/buscar/").param("q", "João"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.clientes", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/agencias"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        mockMvc.perform(get("/api/taxas-mercado"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));
    }
}
