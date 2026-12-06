package com.unoesc.analisecredito.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração da documentação interativa OpenAPI 3 / Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Sistema de Análise e Risco de Crédito API")
                .version("1.0.0")
                .description(
                    "API REST completa de CRUD desenvolvida em Java 17, Spring Boot 3, Maven e MySQL "
                        + "para gestão de clientes, linhas de crédito, propostas de crédito, simulação "
                        + "financeira (Tabela Price e Sistema SAC) e motor automático de análise de risco."
                )
                .contact(new Contact()
                    .name("Fábio Jean Boness — Projeto Integrador Unoesc")
                )
                .license(new License()
                    .name("Uso Acadêmico")
                )
            );
    }
}
