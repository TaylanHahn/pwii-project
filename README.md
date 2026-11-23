# NULLBANK — Backend de Gestão Financeira em Microsserviços (Quarkus)

Projeto Final da disciplina de **Programação para Web II** (IFRS — Campus Porto Alegre).  
**Professor:** Rodrigo Prestes Machado  
**Aluno:** Taylan Hahn Fernandes

---

## 1. Arquitetura do Sistema

O **NULLBANK** é dividido em dois microsserviços independentes desenvolvidos em **Java 21** com **Quarkus**, cada um com seu próprio banco de dados **PostgreSQL**:

1. **`finance-service` (Porta `8080` | PostgreSQL `5432`)**:
    - Responsável pelo cadastro/autenticação de usuários e emissão de tokens **JWT (RBAC)** com papel `USER`.
    - Gerencia o CRUD de categorias (`categories`), o CRUD de transações (`transactions`), o resumo de fluxo de caixa (`/finance/summary`) e o controle de planos e assinaturas (`FREE` e `PRO`).
2. **`analytics-service` (Porta `8081` | PostgreSQL `5433`)**:
    - Responsável pela geração e histórico de relatórios analíticos (`report_snapshots`).
    - Comunica-se de forma síncrona com o `finance-service` via **MicroProfile REST Client**, propagando automaticamente o token JWT recebido no cabeçalho `Authorization`.
    - Orquestra a elegibilidade em tempo real: consulta `GET /subscriptions/me` no `finance-service`; se o plano for `FREE`, bloqueia com `403 Forbidden`. Se for `PRO`, consome `GET /finance/summary` e `GET /transactions`, calcula a taxa de poupança (`savingsRatePercent`), os gastos agrupados por categoria e a maior despesa individual, e persiste o snapshot no `analytics_db`.
    - Implementa **Tolerância a Falhas** com `@Timeout`, `@Retry`, `@CircuitBreaker` e `@Fallback`.

---

## 2. Como Subir o Ambiente

### Passo 1: Gerar o Par de Chaves RSA do JWT
> **Nota Acadêmica:** Em produção, chaves privadas nunca devem ser versionadas no repositório e são injetadas via variáveis de ambiente ou cofre de segredos (Vault/AWS Secrets Manager). Para facilitar a correção e execução local deste trabalho acadêmico, se não estiver utilizando o DevContainer (que já executa este comando automaticamente), rode na raiz do projeto:

```bash
openssl genrsa -out /tmp/rsaPrivateKey.pem 2048 && \
openssl pkcs8 -topk8 -nocrypt -inform pem -in /tmp/rsaPrivateKey.pem -outform pem -out finance-service/src/main/resources/privateKey.pem && \
openssl rsa -in /tmp/rsaPrivateKey.pem -pubout -outform pem -out finance-service/src/main/resources/publicKey.pem && \
cp finance-service/src/main/resources/publicKey.pem analytics-service/src/main/resources/publicKey.pem && \
rm -f /tmp/rsaPrivateKey.pem
```

### Passo 2: Subir os Bancos de Dados PostgreSQL
Na raiz do projeto, execute:
```bash
docker compose up -d
```
Isso iniciará:
- `nullbank-finance-db` na porta `5432`
- `nullbank-analytics-db` na porta `5433`

### Passo 3: Iniciar os Microsserviços
Em dois terminais separados:

**Terminal 1 (`finance-service` na porta 8080):**
```bash
cd finance-service
mvn quarkus:dev
```

**Terminal 2 (`analytics-service` na porta 8081):**
```bash
cd analytics-service
mvn quarkus:dev
```

---

## 3. Roteiro Completo de Demonstração via `curl`

### 3.1. Registrar um Novo Usuário (Inicia automaticamente no plano `FREE`)
```bash
curl -i -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Taylan Fernandes",
    "email": "taylan@nullbank.dev",
    "password": "password123"
  }'
```

### 3.2. Realizar Login e Exportar o Token JWT
```bash
export TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "taylan@nullbank.dev",
    "password": "password123"
  }' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')

echo "Token gerado: $TOKEN"
```

### 3.3. Consultar Perfil e Assinatura Atual (`FREE`)
```bash
curl -i -X GET http://localhost:8080/users/me \
  -H "Authorization: Bearer $TOKEN"

curl -i -X GET http://localhost:8080/subscriptions/me \
  -H "Authorization: Bearer $TOKEN"
```

### 3.4. Criar Categorias Financeiras
```bash
# Categoria 1: Salário
curl -i -X POST http://localhost:8080/categories \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Salario", "description": "Receitas de trabalho e estagio"}'

# Categoria 2: Moradia
curl -i -X POST http://localhost:8080/categories \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Moradia", "description": "Aluguel, luz e internet"}'

# Categoria 3: Alimentação
curl -i -X POST http://localhost:8080/categories \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Alimentacao", "description": "Mercado e refeicoes"}'
```

### 3.5. Registrar Transações (Receitas e Despesas)
```bash
# Receita: R$ 4.500,00 (Categoria 1)
curl -i -X POST http://localhost:8080/transactions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Bolsa Estagio + Freelance",
    "amount": 4500.00,
    "type": "INCOME",
    "transactionDate": "2026-11-01",
    "categoryId": 1
  }'

# Despesa 1: R$ 1.350,00 (Categoria 2 - Moradia)
curl -i -X POST http://localhost:8080/transactions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Aluguel e Condominio",
    "amount": 1350.00,
    "type": "EXPENSE",
    "transactionDate": "2026-11-02",
    "categoryId": 2
  }'

# Despesa 2: R$ 650,00 (Categoria 3 - Alimentação)
curl -i -X POST http://localhost:8080/transactions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Compras do Mes no Supermercado",
    "amount": 650.00,
    "type": "EXPENSE",
    "transactionDate": "2026-11-03",
    "categoryId": 3
  }'
```

### 3.6. Consultar Resumo de Caixa no Finance Service
```bash
curl -i -X GET http://localhost:8080/finance/summary \
  -H "Authorization: Bearer $TOKEN"
```

### 3.7. Cenário de Bloqueio: Tentar Gerar Relatório no Analytics sendo `FREE` (Retorna `403 Forbidden`)
```bash
curl -i -X POST http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```

### 3.8. Fazer Upgrade da Assinatura para `PRO`
```bash
curl -i -X POST http://localhost:8080/subscriptions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"planCode": "PRO"}'
```

### 3.9. Gerar Relatório Financeiro no Analytics (Agora com Plano `PRO` — Retorna `201 Created`)
```bash
curl -i -X POST http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```

### 3.10. Consultar Histórico de Relatórios Salvos no `analytics_db`
```bash
curl -i -X GET http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```

### 3.11. Cenário de Resiliência (Fallback): Derrubar o `finance-service` e Chamar o Analytics
Pare o `finance-service` (`Ctrl+C` no Terminal 1) e execute:
```bash
curl -i -X POST http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```
O `analytics-service` tentará reconectar (`@Retry`), identificará a falha e acionará o método `generateReportFallback` (`@Fallback`), respondendo com `503 Service Unavailable` e uma mensagem amigável.

### 3.12. Verificar Observabilidade (Health Checks e Métricas Prometheus)
```bash
curl -s http://localhost:8080/q/health
curl -s http://localhost:8081/q/health
curl -s http://localhost:8080/q/metrics | grep nullbank
curl -s http://localhost:8081/q/metrics | grep nullbank
```

---

## 4. Explicação de Cada Classe do Projeto

### `finance-service`
- **`domain/User.java`**: Entidade JPA (`users`) que armazena nome, e-mail único, hash Bcrypt da senha e papel `USER`.
- **`domain/Category.java`**: Entidade JPA (`categories`) vinculada ao `User` dono da categoria.
- **`domain/Transaction.java`**: Entidade JPA (`transactions`) que representa receitas (`INCOME`) e despesas (`EXPENSE`), vinculada a uma `Category` e a um `User`.
- **`domain/Plan.java`**: Entidade JPA (`plans`) carregada via `import.sql` com os planos `FREE` e `PRO`.
- **`domain/Subscription.java`**: Entidade JPA (`subscriptions`) que relaciona cada usuário ao seu plano ativo (`FREE` ou `PRO`).
- **`repository/*Repository.java`**: Cinco repositórios implementando `PanacheRepository`, garantindo que todas as buscas de categorias, transações e assinaturas filtrem pelo `userId` autenticado.
- **`service/AuthService.java`**: Cria usuários com senha criptografada via `BcryptUtil`, vincula a assinatura inicial `FREE` e assina o token JWT contendo `sub` (ID do usuário), `upn` (e-mail) e `groups` (`USER`).
- **`service/CategoryService.java`**: Implementa as regras de negócio de categorias, impedindo a exclusão de categorias que já possuem transações associadas (`409 Conflict`).
- **`service/TransactionService.java`**: Valida tipos (`INCOME`/`EXPENSE`), garante que o usuário só utilize categorias próprias e calcula o resumo financeiro (`totalIncome`, `totalExpense`, `balance`).
- **`service/SubscriptionService.java`**: Consulta e altera em tempo real o plano do usuário entre `FREE` e `PRO`.
- **`resource/dto/FinanceDtos.java`**: Centraliza todos os `record`s imutáveis de entrada e saída com anotações do Bean Validation (`@NotBlank`, `@Positive`, `@Email`).
- **`resource/ApiException.java` e `GlobalExceptionMapper.java`**: Interceptam exceções de negócio e erros de validação, convertendo-os em respostas HTTP padronizadas (`400`, `401`, `403`, `404`, `409`).
- **`resource/FinanceHealthCheck.java`**: Expõe as sondas `@Liveness` e `@Readiness` (validando a conexão com o `finance_db` e a carga dos planos).
- **`resource/*Resource.java`**: Endpoints REST protegidos com `@RolesAllowed("USER")`, extraindo o `userId` exclusivamente de `jwt.getSubject()`.

### `analytics-service`
- **`domain/ReportSnapshot.java`**: Entidade JPA (`report_snapshots`) baseada em `PanacheEntityBase` que armazena o histórico de relatórios gerados. Guarda `userId` apenas como um `Long` (referência lógica externa sem chave estrangeira).
- **`client/FinanceClient.java`**: Interface `@RegisterRestClient` com `@RegisterClientHeaders` para propagar o token JWT do usuário ao `finance-service` nas chamadas a `/subscriptions/me`, `/finance/summary` e `/transactions`.
- **`service/AnalyticsService.java`**: Orquestra a verificação do plano `PRO` (`403` se `FREE`), realiza os cálculos analíticos (gastos agrupados por categoria, maior despesa e taxa percentual de economia) e aplica `@Timeout`, `@Retry`, `@CircuitBreaker` e `@Fallback`.
- **`resource/dto/AnalyticsDtos.java`**: `record`s que mapeiam o retorno do REST Client e o JSON final do relatório.
- **`resource/ApiException.java` e `GlobalExceptionMapper.java`**: Padronizam os retornos de erro (`403` para plano `FREE` e `503` quando o `Fallback` é acionado).
- **`resource/AnalyticsHealthCheck.java`**: Expõe `@Liveness` e `@Readiness` verificando a disponibilidade do `analytics_db`.
- **`resource/AnalyticsResource.java`**: Expõe `POST /analytics/reports` e `GET /analytics/reports` protegidos por `@RolesAllowed("USER")`.