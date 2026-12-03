# NULLBANK — Microsserviços Financeiros (Quarkus)

Projeto Final da disciplina de **Programação para Web II** (IFRS — Campus Porto Alegre).  
**Professor:** Rodrigo Prestes Machado  
**Aluno:** Taylan Hahn Fernandes

## Arquitetura

Sistema backend em **Java 21** + **Quarkus**, dividido em dois microsserviços com bancos **PostgreSQL** isolados:

| Serviço | Porta | Banco | Responsabilidade |
| :--- | :--- | :--- | :--- |
| **`finance-service`** | `8080` | `finance_db` (`5432`) | Autenticação JWT (`RBAC`), perfil, categorias, transações, resumo de caixa e planos (`FREE`/`PRO`). |
| **`analytics-service`** | `8081` | `analytics_db` (`5433`) | Geração e histórico de relatórios (`report_snapshots`) via REST Client síncrono com propagação JWT, `@Timeout`, `@Retry`, `@CircuitBreaker` e `@Fallback`. |

---

## Como Executar

> Se abrir o projeto pelo **DevContainer** (`.devcontainer/devcontainer.json`), o passo das chaves RSA já é executado automaticamente na criação do container.

### 1. Gerar as chaves RSA do JWT (execução local)
Na raiz do projeto (Linux/macOS/Git Bash):

```bash
openssl genrsa -out /tmp/rsaPrivateKey.pem 2048 && \
openssl pkcs8 -topk8 -nocrypt -inform pem -in /tmp/rsaPrivateKey.pem -outform pem -out finance-service/src/main/resources/privateKey.pem && \
openssl rsa -in /tmp/rsaPrivateKey.pem -pubout -outform pem -out finance-service/src/main/resources/publicKey.pem && \
cp finance-service/src/main/resources/publicKey.pem analytics-service/src/main/resources/publicKey.pem && \
rm -f /tmp/rsaPrivateKey.pem
```

### 2. Subir os bancos PostgreSQL
```bash
docker compose up -d
```

### 3. Iniciar os dois microsserviços
Em dois terminais separados:

```bash
# Terminal 1 (porta 8080)
cd finance-service && mvn quarkus:dev

# Terminal 2 (porta 8081)
cd analytics-service && mvn quarkus:dev
```

---

## Rodar os Testes Automatizados

Os testes unitários (JUnit 5 + Mockito) validam as regras de negócio, o bloqueio do plano `FREE`, o fallback e o tratamento de erros sem precisar subir os bancos ou gerar as chaves RSA:

```bash
mvn -f finance-service/pom.xml test
mvn -f analytics-service/pom.xml test
```

---

## Endpoints Principais

### `finance-service` (`http://localhost:8080`)
- `POST /auth/register` e `POST /auth/login` — Cadastro (inicia no plano `FREE`) e login com emissão do JWT.
- `GET /users/me` — Dados do usuário autenticado.
- `GET`, `POST`, `PUT /{id}`, `DELETE /{id}` `/categories` — CRUD de categorias.
- `GET`, `POST`, `PUT /{id}`, `DELETE /{id}` `/transactions` — CRUD de transações (`INCOME` / `EXPENSE`).
- `GET /finance/summary` — Resumo de receitas, despesas e saldo.
- `GET /subscriptions/me` e `POST /subscriptions` — Consulta e troca de plano (`FREE` / `PRO`).

### `analytics-service` (`http://localhost:8081`)
- `POST /analytics/reports` — Valida plano `PRO` no `finance-service`, calcula indicadores e salva snapshot.
- `GET /analytics/reports` — Lista histórico de relatórios do usuário.

---

## Como Testar o Fluxo Completo

> Prefere usar um cliente HTTP visual (**Flashpost**, **Thunder Client**, **Insomnia** ou **Postman**)? Veja o passo a passo com todos os JSONs prontos para copiar em **[testes-sugeridos.md](./testes-sugeridos.md)**.

### Via terminal (`curl`)

### 1. Registrar usuário e salvar o token JWT
```bash
curl -i -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Taylan Fernandes","email":"taylan@nullbank.dev","password":"password123"}'

export TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"taylan@nullbank.dev","password":"password123"}' \
  | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
```

### 2. Cadastrar categoria, transações e checar resumo
```bash
curl -s -X POST http://localhost:8080/categories \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Salario","description":"Receitas"}'

curl -s -X POST http://localhost:8080/categories \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Moradia","description":"Aluguel e contas"}'

curl -s -X POST http://localhost:8080/transactions \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"description":"Salario","amount":4500.00,"type":"INCOME","transactionDate":"2026-11-01","categoryId":1}'

curl -s -X POST http://localhost:8080/transactions \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"description":"Aluguel","amount":1350.00,"type":"EXPENSE","transactionDate":"2026-11-02","categoryId":2}'

curl -s http://localhost:8080/finance/summary -H "Authorization: Bearer $TOKEN"
```

### 3. Validar bloqueio no plano `FREE` (`403 Forbidden`)
```bash
curl -i -X POST http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```

### 4. Fazer upgrade para `PRO` e gerar/listar relatórios (`201 Created`)
```bash
curl -i -X POST http://localhost:8080/subscriptions \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"planCode":"PRO"}'

curl -i -X POST http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"

curl -i -X GET http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Testar tolerância a falhas (`Fallback` -> `503 Service Unavailable`)
Pare o `finance-service` (`Ctrl+C` no Terminal 1) e chame o relatório novamente:
```bash
curl -i -X POST http://localhost:8081/analytics/reports \
  -H "Authorization: Bearer $TOKEN"
```

### 6. Observabilidade (Health Checks e Métricas)
```bash
curl -s http://localhost:8080/q/health
curl -s http://localhost:8081/q/health
curl -s http://localhost:8080/q/metrics | grep nullbank
curl -s http://localhost:8081/q/metrics | grep nullbank
```
