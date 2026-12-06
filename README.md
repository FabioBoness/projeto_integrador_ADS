# Sistema de Análise e Risco de Crédito (Java 17 + Spring Boot 3.4 + MySQL + Thymeleaf + Swagger)

Sistema completo de **Análise e Risco de Crédito** migrado integralmente para **Java 17**, **Spring Boot 3.4**, **MySQL**, **Maven**, **Thymeleaf** e **Swagger/OpenAPI 3**, mantendo todas as telas, estilos, fluxos operacionais e regras de negócio do projeto original, além da API REST CRUD completa e documentada.

---

## Usuários de Demonstração (Portal Web)

Com `APP_SEED_ENABLED=true`, o sistema inicializa automaticamente agências, taxas de mercado, 5 linhas de crédito parametrizadas, 10 clientes, 15 propostas (`PROP-0001` a `PROP-0015`) e 5 perfis de acesso:

| Usuário | Senha | Perfil / Alçada |
| :--- | :--- | :--- |
| `admin` | `123456` | Administrador Geral (Visão Geral — Nível 4) |
| `joao.silva` | `123456` | Analista de Crédito (Nível 1) |
| `maria.oliveira` | `123456` | Gerente de Alçada (Nível 2) |
| `carlos.santos` | `123456` | Superintendente Regional (Nível 3) |
| `ana.costa` | `123456` | Diretora de Crédito e Risco (Nível 4) |

---

## Módulos do Portal Web

1. **Login e Autenticação por Sessão (`/login`, `/logout`)** — Controle de acesso por permissões de módulo e nível de alçada (1 a 4).
2. **Dashboard (`/`)** — KPIs gerenciais, gráfico de rosca por status, gráfico de barras por linha de crédito e tabela de propostas recentes.
3. **Cadastro de Proposta (`/propostas/novo`)** — Busca dinâmica de clientes (modal por nome ou CPF/CNPJ completo), validação em tempo real dos limites da linha, carência, sistemas de amortização (`SAC Pré-fixado`, `SAC Pós-fixado`, `Price`, `SPV`), indexador automático, garantias, upload dinâmico de documentação exigida pela linha e parecer do proponente.
4. **Análise de Propostas (`/analises` e `/analises/{id}`)** — 5 abas completas (*Dados da Proposta*, *Análise Financeira* com cronograma parcela a parcela e gráfico de custos, *Análise de Risco* com pesos parametrizados e alertas de enquadramento, *Parecer e Votação Melhor de 3* por alçadas 1–4, e *Documentos* com checklist e upload/download).
5. **Histórico de Análises (`/historico`)** — Filtros combinados (cliente, nº proposta, linha, sistema, status e período) + **Exportação CSV** compatível com Excel (UTF-8 BOM).
6. **Gerenciamento de Parâmetros (`/parametros`)** — 5 sub-abas: *Linhas de Crédito*, *Critérios de Análise* (pesos somando 100%), *Políticas de Risco & Alçadas*, *Taxas e Índices de Mercado* (CDI, Selic, IPCA, TR, TJLP) e *Documentação por Linha*.
7. **Configurações (`/instituicao` e `/usuarios`)** — Gestão completa de **Agências** e **Usuários / Permissões / Alçadas / Vínculo com Agências**.

---

## Atendimento aos Critérios de Avaliação

| Critério | Implementação no Projeto |
| :--- | :--- |
| **CRUD Completo (4,0 pts)** | Operações completas de **Criar (`POST`)**, **Ler (`GET`)**, **Atualizar (`PUT` / `PATCH`)** e **Excluir (`DELETE`)** via API REST e interface web para **Clientes**, **Linhas de Crédito**, **Propostas de Crédito**, **Agências** e **Taxas de Mercado**. |
| **Qualidade de Código, Boas Práticas e Testes (2,0 pts)** | Arquitetura em camadas (`controller`, `service`, `repository`, `domain`, `dto`, `exception`, `config`), DTOs imutáveis com Java `record` e Bean Validation, tratamento global de exceções (`@RestControllerAdvice`) e **7 suítes de testes automatizados** (unitários com JUnit 5/Mockito e testes de integração completos de API + Portal Web com `@SpringBootTest` + `MockMvc`). |
| **Integração com MySQL (2,0 pts)** | Persistência relacional com Spring Data JPA / Hibernate e driver oficial `mysql-connector-j`, índices otimizados, chaves estrangeiras, `@EntityGraph` para evitar consultas N+1 e script DDL de referência em `docs/schema-mysql.sql`. |
| **Documentação Swagger / OpenAPI (1,0 pt)** | Documentação interativa via `springdoc-openapi-starter-webmvc-ui` acessível em `/swagger-ui.html` (link direto também no menu lateral do portal e na tela de login). |
| **Maven (1,0 pt)** | Gerenciamento de dependências e ciclo de build estruturado no `pom.xml` com `spring-boot-maven-plugin` e pipeline CI em `.github/workflows/ci.yml`. |

---

## Endpoints da API REST (`/swagger-ui.html`)

- **Clientes (`/api/clientes`)**: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` + busca rápida `/api/clientes/buscar/?q=...`
- **Linhas de Crédito (`/api/linhas-credito`)**: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`
- **Propostas & Simulador (`/api/propostas`)**: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `PATCH /{id}/status`, `DELETE /{id}`, `GET /{id}/cronograma`, `POST /simular`
- **Agências (`/api/agencias`)**: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`
- **Taxas de Mercado (`/api/taxas-mercado`)**: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`
- **Saúde**: `GET /api/status` e `GET /actuator/health`

---

## Execução Local

### Pré-requisitos
- **Java JDK 17** (ou superior)
- **Apache Maven 3.9+**
- **MySQL 8+** (para execução da aplicação; os testes usam H2 em memória em modo MySQL)

### Executar testes automatizados
```powershell
mvn test
```

### Compilar e iniciar a aplicação
```powershell
mvn clean package -DskipTests
java -jar target/analise-credito-api.jar
```
Acesse no navegador:
- **Portal Web:** `http://localhost:8080/` (login padrão: `admin` / `123456`)
- **Swagger / OpenAPI:** `http://localhost:8080/swagger-ui.html`

---

## Deploy na Nuvem (Render + Aiven MySQL)

O repositório possui `Dockerfile` e `render.yaml` prontos para deploy automático no **Render** conectado a um banco **MySQL 8** (ex.: Aiven), configurando apenas as variáveis de ambiente:
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `APP_SEED_ENABLED=true`
