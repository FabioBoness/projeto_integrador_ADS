# Sistema de Análise e Risco de Crédito — API REST (Java + Spring Boot + MySQL)

Aplicação completa de **CRUD** desenvolvida em **Java 17**, **Spring Boot 3.4**, **MySQL**, **Maven** e **Swagger/OpenAPI 3** para gestão de clientes proponentes, linhas de crédito, propostas de crédito, simulação financeira (**Tabela Price** e **Sistema SAC**) e **Motor de Decisão de Crédito**.

Projeto estruturado para atendimento completo aos critérios da atividade acadêmica (Unoesc — Fábio Jean Boness) e pronto para publicação no GitHub e hospedagem no **Render** (via `Dockerfile` automático na nuvem, sem precisar instalar Docker no PC) ou **Railway**.

---

## Atendimento aos Critérios de Avaliação

| Critério | Implementação no Projeto |
| :--- | :--- |
| **CRUD Completo (4,0 pts)** | Operações completas de **Criar (`POST`)**, **Ler (`GET` lista e por ID)**, **Atualizar (`PUT` / `PATCH`)** e **Excluir (`DELETE`)** para **Clientes**, **Linhas de Crédito** e **Propostas de Crédito**, além de simulação financeira Price/SAC e cálculo automático de risco. |
| **Qualidade de Código, Boas Práticas e Testes (2,0 pts)** | Arquitetura em camadas (`controller`, `service`, `repository`, `domain`, `dto`, `exception`, `config`), DTOs imutáveis com Java `record` e Bean Validation, tratamento global de exceções (`@RestControllerAdvice`), Javadocs explicativos e **4 suítes de testes automatizados** (unitários com JUnit 5/Mockito e teste de integração completo com `@SpringBootTest` + `MockMvc`). |
| **Integração com MySQL (2,0 pts)** | Persistência relacional com Spring Data JPA / Hibernate e driver oficial `mysql-connector-j`, índices otimizados, integridade referencial por chaves estrangeiras, configuração via variáveis de ambiente e script DDL de referência em `docs/schema-mysql.sql`. |
| **Documentação Swagger / OpenAPI (1,0 pt)** | Documentação interativa via `springdoc-openapi-starter-webmvc-ui` acessível em `/swagger-ui.html` (e redirecionamento automático a partir da rota raiz `/`), com descrições e exemplos em todos os endpoints e DTOs. |
| **Maven (1,0 pt)** | Gerenciamento de dependências e ciclo de build estruturado no `pom.xml` com `spring-boot-maven-plugin` e pipeline CI em `.github/workflows/ci.yml`. |

---

## Arquitetura e Estrutura de Pastas

```text
.
├── pom.xml                                        # Dependências e build Maven (Java 17 + Spring Boot 3.4)
├── nixpacks.toml                                  # Build nativo Java 17 + Maven (sem Docker) para Railway/Koyeb
├── Procfile                                       # Comando de inicialização web para plataformas PaaS
├── system.properties                              # Definição explícita do runtime Java 17
├── .env.example                                   # Modelo de variáveis de ambiente
├── docs/
│   └── schema-mysql.sql                           # Script SQL DDL de referência para MySQL 8+
└── src/
    ├── main/
    │   ├── java/com/unoesc/analisecredito/
    │   │   ├── AnaliseCreditoApplication.java     # Classe principal Spring Boot
    │   │   ├── config/                            # OpenApiConfig, CorsConfig, DataInitializer
    │   │   ├── controller/                        # Endpoints REST + redirecionamento para Swagger
    │   │   ├── domain/
    │   │   │   ├── entity/                        # Entidades JPA (Cliente, LinhaCredito, PropostaCredito)
    │   │   │   └── enums/                         # TipoPessoa, SistemaAmortizacao, StatusProposta, ClassificacaoRisco
    │   │   ├── dto/                               # Records de entrada/saída validados com Jakarta Validation
    │   │   ├── exception/                         # Exceções de domínio e GlobalExceptionHandler
    │   │   ├── repository/                        # Interfaces Spring Data JPA
    │   │   └── service/                           # Regras de negócio, Calculadora Price/SAC e Motor de Risco
    │   └── resources/
    │       └── application.yml                    # Configuração MySQL, JPA, Swagger e Actuator
    └── test/
        ├── java/com/unoesc/analisecredito/
        │   ├── controller/                        # Teste de integração CRUD + OpenAPI (MockMvc)
        │   └── service/                           # Testes unitários (Calculadora, Motor de Risco, ClienteService)
        └── resources/
            └── application-test.yml               # Profile de teste isolado com H2 em modo compatibilidade MySQL
```

---

## Endpoints da API REST

Ao iniciar a aplicação, acesse o Swagger UI em **`http://localhost:8080/swagger-ui.html`** (ou apenas **`http://localhost:8080/`**).

### Clientes (`/api/clientes`)
- `GET /api/clientes` — Lista todos os clientes (filtro opcional `?nome=...`)
- `GET /api/clientes/{id}` — Consulta cliente por ID
- `POST /api/clientes` — Cadastra um novo cliente (PF ou PJ)
- `PUT /api/clientes/{id}` — Atualiza os dados de um cliente
- `DELETE /api/clientes/{id}` — Exclui cliente (bloqueado se houver propostas vinculadas)

### Linhas de Crédito (`/api/linhas-credito`)
- `GET /api/linhas-credito` — Lista linhas de crédito (filtro opcional `?apenasAtivas=true`)
- `GET /api/linhas-credito/{id}` — Consulta linha de crédito por ID
- `POST /api/linhas-credito` — Cadastra nova linha de crédito e parâmetros de risco
- `PUT /api/linhas-credito/{id}` — Atualiza parâmetros da linha de crédito
- `DELETE /api/linhas-credito/{id}` — Exclui linha de crédito (bloqueado se houver propostas vinculadas)

### Propostas de Crédito & Simulador (`/api/propostas`)
- `GET /api/propostas` — Lista propostas (filtros opcionais `?status=...` e `?clienteId=...`)
- `GET /api/propostas/{id}` — Consulta proposta e diagnóstico completo de risco
- `POST /api/propostas` — Cria proposta e executa automaticamente o Motor de Decisão de Crédito
- `PUT /api/propostas/{id}` — Atualiza proposta e recalcula todos os indicadores financeiros e de risco
- `PATCH /api/propostas/{id}/status` — Delibera manualmente o status (`APROVADO`, `APROVADO_COM_RESSALVA`, `REPROVADO`, `CANCELADA`)
- `DELETE /api/propostas/{id}` — Exclui proposta
- `GET /api/propostas/{id}/cronograma` — Gera o cronograma mês a mês de amortização da proposta
- `POST /api/propostas/simular` — Executa simulação avulsa pela Tabela Price ou Sistema SAC

### Saúde da Aplicação
- `GET /api/status` — Status simplificado da API
- `GET /actuator/health` — Health check padrão Spring Boot Actuator

---

## Execução Local

### Pré-requisitos
- **Java JDK 17** (ou superior)
- **Apache Maven 3.9+**
- **MySQL 8+** rodando localmente (porta `3306`)

### 1. Configurar o banco MySQL
O parâmetro `createDatabaseIfNotExist=true` já cria o banco `analise_credito` automaticamente caso o usuário tenha permissão. Opcionalmente, você pode executar o script `docs/schema-mysql.sql`.

Ajuste as variáveis de ambiente (ou copie `.env.example`) caso sua senha do MySQL não seja `root`:
```powershell
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="sua_senha_mysql"
```

### 2. Executar os testes automatizados
Os testes utilizam o perfil `test` (H2 em modo MySQL em memória), portanto rodam de forma isolada sem depender de um servidor MySQL externo:
```powershell
mvn test
```

### 3. Compilar e iniciar a aplicação
```powershell
mvn clean package -DskipTests
java -jar target/analise-credito-api.jar
```
Ou diretamente via plugin Maven:
```powershell
mvn spring-boot:run
```

Acesse no navegador: **`http://localhost:8080/`** (redireciona automaticamente para o Swagger UI).

---

## Publicação no GitHub e Hospedagem na Nuvem

### Passo 1 — Publicar no GitHub
```bash
git init
git add .
git commit -m "Implementa API REST CRUD em Java, Spring Boot, MySQL, Maven e Swagger"
git branch -M main
git remote add origin https://github.com/SEU_USUARIO/SEU_REPOSITORIO.git
git push -u origin main
```

### Passo 2 — Deploy no Render + MySQL gratuito (Aiven ou TiDB Cloud)
> **Observação:** Você **não precisa instalar Docker no seu computador**. O próprio Render lê o `Dockerfile` diretamente do seu repositório no GitHub e faz o build na nuvem automaticamente.

1. **Criar o banco MySQL gratuito** (pois o Render não oferece MySQL gerenciado gratuito):
   - Crie uma conta gratuita no [Aiven](https://aiven.io) (plano *Free MySQL*) ou [TiDB Cloud](https://tidbcloud.com) (*Serverless MySQL*).
   - Crie um banco de dados MySQL e anote **Host**, **Porta**, **Nome do Banco**, **Usuário** e **Senha**.
2. **Criar o Web Service no Render:**
   - Acesse [dashboard.render.com](https://dashboard.render.com), clique em **New + → Web Service** e conecte seu repositório do GitHub (`projeto_integrador_ADS`).
   - O Render detectará automaticamente o **Runtime: Docker** pelo `Dockerfile`. Escolha o plano **Free**.
3. **Configurar as Variáveis de Ambiente no Render (Environment Variables):**
   - `SPRING_DATASOURCE_URL` = `jdbc:mysql://SEU_HOST:SUA_PORTA/SEU_BANCO?sslMode=REQUIRED&serverTimezone=America/Sao_Paulo`
   - `SPRING_DATASOURCE_USERNAME` = `SEU_USUARIO`
   - `SPRING_DATASOURCE_PASSWORD` = `SUA_SENHA`
   - `APP_SEED_ENABLED` = `true`
4. Clique em **Create Web Service**. Quando o status ficar **Live**, abra a URL gerada pelo Render — a interface web completa do **Sistema de Análise e Risco de Crédito** abrirá na página inicial (`/`), com acesso direto ao **Swagger UI** (`/swagger-ui.html`) pelo menu lateral!

### Alternativa — Deploy no Railway (Java nativo + MySQL integrados)
1. Crie uma conta em [railway.com](https://railway.com) e clique em **New Project → Deploy from GitHub repo**.
2. No mesmo projeto, clique em **+ New → Database → Add MySQL**.
3. No serviço da API, referencie `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD` do serviço MySQL e gere o domínio público.

---

## Motor de Decisão de Crédito (Fórmulas Implementadas)
- **Tabela Price:** $PMT = PV \cdot \frac{i(1+i)^n}{(1+i)^n - 1}$
- **Sistema SAC:** $A = \frac{PV}{n}$, $J_k = SD_{k-1} \cdot i$, $P_k = A + J_k$
- **Capacidade de Pagamento Líquida:** $\text{Renda} - \text{Despesas} - \text{Endividamento Atual}$
- **Perda Esperada (Expected Loss):** $EL = EAD \cdot PD \cdot LGD$
- **Classificação de Risco:** Faixas **A** ($\ge 80$), **B** ($\ge 65$), **C** ($\ge 45$) e **D** ($< 45$ ou com restrição/inadimplência ativa).
