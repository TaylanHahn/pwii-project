# Testes Sugeridos — Clientes HTTP (Flashpost, Thunder Client, Insomnia, Postman)

Este guia traz o passo a passo pronto para copiar e rodar em qualquer cliente HTTP após subir os bancos (`docker compose up -d`) e os dois microsserviços (`finance-service` na porta `8080` e `analytics-service` na porta `8081`).

> **Como enviar o Token JWT nas rotas protegidas:**
> A partir do **Passo 3**, envie o token retornado no login usando uma das opções abaixo:
> - **Aba Auth:** selecione **Bearer** e cole apenas o valor de `"token"` (`eyJ...`, sem as aspas).
> - **Aba Headers:** adicione `Authorization` com o valor `Bearer eyJ...` *(a palavra `Bearer`, um espaço e o token)*.
>
> Nos endpoints `POST` e `PUT` que possuem corpo JSON, garanta o header `Content-Type: application/json`.

---

## 1. Registrar um novo usuário
Inicia automaticamente no plano `FREE`.

* **Método:** `POST`
* **URL:** `http://localhost:8080/auth/register`
* **Body (JSON):**
```json
{
  "name": "Taylan Fernandes",
  "email": "taylan@nullbank.dev",
  "password": "password123"
}
```
* **Resultado esperado:** `201 Created` com `"currentPlan": "FREE"`.

---

## 2. Realizar login e copiar o token JWT
* **Método:** `POST`
* **URL:** `http://localhost:8080/auth/login`
* **Body (JSON):**
```json
{
  "email": "taylan@nullbank.dev",
  "password": "password123"
}
```
* **Resultado esperado:** `200 OK` contendo `"token": "eyJ..."`. Copie o valor do token para os próximos passos.

---

## 3. Consultar perfil e assinatura atual (`FREE`)
*(Enviar Bearer Token)*

* **Perfil:** `GET` `http://localhost:8080/users/me` -> **`200 OK`**
* **Assinatura:** `GET` `http://localhost:8080/subscriptions/me` -> **`200 OK`** (`"planCode": "FREE"`, `"allowsAnalytics": false`)

---

## 4. Cadastrar categorias financeiras
*(Enviar Bearer Token)*

* **Método:** `POST`
* **URL:** `http://localhost:8080/categories`

**Categoria 1 (Receita):**
```json
{
  "name": "Salario",
  "description": "Receitas de trabalho e estagio"
}
```

**Categoria 2 (Despesa):**
```json
{
  "name": "Moradia",
  "description": "Aluguel, luz e internet"
}
```

**Categoria 3 (Despesa):**
```json
{
  "name": "Alimentacao",
  "description": "Mercado e refeicoes"
}
```
* **Resultado esperado:** `201 Created` em cada uma (os IDs gerados devem ser `1`, `2` e `3`).
* *(Opcional)* Teste listar com `GET http://localhost:8080/categories` ou editar com `PUT http://localhost:8080/categories/3`.

---

## 5. Registrar transações (receitas e despesas)
*(Enviar Bearer Token)*

* **Método:** `POST`
* **URL:** `http://localhost:8080/transactions`

**Receita (Categoria 1):**
```json
{
  "description": "Bolsa Estagio + Freelance",
  "amount": 4500.00,
  "type": "INCOME",
  "transactionDate": "2026-11-01",
  "categoryId": 1
}
```

**Despesa 1 (Categoria 2):**
```json
{
  "description": "Aluguel e Condominio",
  "amount": 1350.00,
  "type": "EXPENSE",
  "transactionDate": "2026-11-02",
  "categoryId": 2
}
```

**Despesa 2 (Categoria 3):**
```json
{
  "description": "Compras do Mes no Supermercado",
  "amount": 650.00,
  "type": "EXPENSE",
  "transactionDate": "2026-11-03",
  "categoryId": 3
}
```
* **Resultado esperado:** `201 Created` em cada lançamento.
* *(Opcional)* Liste as transações com `GET http://localhost:8080/transactions`.

---

## 6. Consultar resumo de caixa e testar regra de integridade (`409`)
*(Enviar Bearer Token)*

* **Resumo de caixa:** `GET` `http://localhost:8080/finance/summary`
  * **Resultado esperado:** `200 OK` (`totalIncome: 4500.00`, `totalExpense: 2000.00`, `balance: 2500.00`, `transactionCount: 3`).
* **Bloqueio de exclusão com vínculo:** `DELETE` `http://localhost:8080/categories/2`
  * **Resultado esperado:** **`409 Conflict`** (`"Não é possível excluir uma categoria que possui transações vinculadas."`).

---

## 7. Validar bloqueio do Analytics no plano `FREE` (`403`)
*(Enviar Bearer Token — sem Body)*

* **Método:** `POST`
* **URL:** `http://localhost:8081/analytics/reports`
* **Resultado esperado:** **`403 Forbidden`** informando que relatórios são exclusivos do plano `PRO`.

---

## 8. Fazer upgrade para `PRO` e gerar relatório (`201`)
*(Enviar Bearer Token)*

1. **Trocar assinatura para `PRO`:**
   * **Método:** `POST`
   * **URL:** `http://localhost:8080/subscriptions`
   * **Body (JSON):**
   ```json
   {
     "planCode": "PRO"
   }
   ```
   * **Resultado esperado:** `200 OK` (`"planCode": "PRO"`, `"allowsAnalytics": true`).

2. **Gerar relatório analítico:**
   * **Método:** `POST`
   * **URL:** `http://localhost:8081/analytics/reports` *(sem Body)*
   * **Resultado esperado:** **`201 Created`** com `savingsRatePercent`, `topExpenseCategory`, `biggestExpenseDescription`, `biggestExpenseAmount` e `expensesByCategory`.

3. **Consultar histórico de relatórios salvos:**
   * **Método:** `GET`
   * **URL:** `http://localhost:8081/analytics/reports`
   * **Resultado esperado:** `200 OK` com a lista de snapshots armazenados no `analytics_db`.

---

## 9. Testar tolerância a falhas (`Fallback` -> `503`)
*(Enviar Bearer Token — sem Body)*

1. No terminal onde o `finance-service` (`8080`) está rodando, pressione `Ctrl + C` para simular indisponibilidade.
2. Envie novamente `POST` `http://localhost:8081/analytics/reports`.
3. **Resultado esperado:** **`503 Service Unavailable`** com a mensagem amigável retornada pelo `generateReportFallback`.

---

## 10. Observabilidade (Health Checks e Métricas)
*(Rotas abertas, não precisa de token)*

* `GET` `http://localhost:8081/q/health` -> `200 OK` (`"status": "UP"`)
* `GET` `http://localhost:8081/q/metrics` -> `200 OK` (métricas Prometheus, incluindo contadores `nullbank_*`)
* *(Com o `finance-service` ativo)* `GET` `http://localhost:8080/q/health` e `GET` `http://localhost:8080/q/metrics`
