# Financial Optimizer API
### Hackathon ADA 2026 — Artemisia Elas+ Tech | Tema 4.2

> **Motor de Otimização de Decisões Financeiras** — API REST que recomenda a melhor combinação de gastos a cortar e investimentos a priorizar para maximizar ROI dentro de um orçamento, usando o algoritmo da Mochila (Knapsack DP) e explicações em linguagem natural via LLM (Spring AI + RAG).

---

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 (records, sealed classes, virtual threads, switch expressions) |
| Framework | Spring Boot 3.3.4 |
| Segurança | Spring Security + JWT (JJWT 0.12.6) |
| Persistência | Spring Data JPA + H2 (dev) / PostgreSQL (prod) |
| IA | Spring AI 1.0.0 + OpenAI GPT-4o-mini |
| Documentação | OpenAPI 3 / Swagger UI (springdoc 2.6.0) |
| Testes | JUnit 5 + Mockito + MockMvc |
| Padrões | Clean Architecture, Strategy, Factory, Builder, Ports & Adapters |

---

## Como executar (perfil dev — H2 em memória)

### Pré-requisitos
- Java 21+
- Maven 3.9+ (ou use o wrapper `./mvnw`)

### 1. Variáveis de ambiente (opcionais no dev)
```bash
# Necessária para os endpoints /api/ai/**
export SPRING_AI_ANTHROPIC_API_KEY=sua_chave_aqui

# JWT secret (tem default seguro para dev)
export JWT_SECRET=minha-chave-secreta-aqui
```

### 2. Executar
```bash
./mvnw spring-boot:run
```
Ou com o Maven instalado:
```bash
mvn spring-boot:run
```

A aplicação sobe em **http://localhost:8080**

### 3. Swagger UI
```
http://localhost:8080/swagger-ui.html
```

### 4. H2 Console (apenas dev)
```
http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:financial_optimizer_db
User: sa  |  Password: (vazio)
```

---

## Como executar (perfil prod — PostgreSQL)

```bash
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL=jdbc:postgresql://localhost:5432/financial_optimizer
export DATABASE_USERNAME=postgres
export DATABASE_PASSWORD=senha

./mvnw spring-boot:run
```

---

## Rodando os testes

```bash
./mvnw test
```

Os testes de integração usam H2 em memória e mockam o `SpringAiService` (não precisam de chave OpenAI).

---

## Fluxo de uso da API

### 1. Registrar usuário
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"usuario@email.com","password":"senha123","name":"Maria Silva"}'
```

### 2. Fazer login e obter JWT
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"usuario@email.com","password":"senha123"}'
# Resposta: {"token":"eyJ...","email":"..."}
TOKEN="eyJ..."
```

### 3. Criar perfil financeiro
```bash
curl -X POST http://localhost:8080/api/profile \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"monthlyIncome":8000,"totalBudget":3000,"savingsGoal":1000,"riskTolerance":"MEDIUM"}'
```

### 4. Importar transações da API externa (DummyJson — virtual threads)
```bash
curl -X POST http://localhost:8080/api/transactions/ingest \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Adicionar opções de investimento
```bash
curl -X POST http://localhost:8080/api/investments \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name":"Tesouro Direto IPCA+",
    "description":"Renda fixa indexada à inflação",
    "requiredAmount":1000,
    "expectedRoi":12.5,
    "riskLevel":"LOW",
    "priorityScore":9,
    "category":"FIXED_INCOME"
  }'
```

### 6. Executar otimização (algoritmo Knapsack DP)
```bash
curl -X POST http://localhost:8080/api/optimization/run \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"strategyType":"MAXIMIZE_ROI","budgetConstraint":2000}'
# Resposta: carteira otimizada com itens selecionados pelo DP
RESULT_ID="<id do resultado>"
```

### 7. Explicar resultado com LLM + RAG
```bash
curl -X POST http://localhost:8080/api/ai/explain/$RESULT_ID \
  -H "Authorization: Bearer $TOKEN"
# Requer SPRING_AI_ANTHROPIC_API_KEY configurada
```

### 8. Q&A financeiro livre
```bash
curl -X POST http://localhost:8080/api/ai/ask \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"question":"Quais gastos devo cortar primeiro para atingir minha meta de poupança?"}'
```

---

## Endpoints

| Método | Path | Descrição |
|---|---|---|
| POST | `/api/auth/register` | Registrar usuário |
| POST | `/api/auth/login` | Login → JWT |
| POST | `/api/profile` | Criar/atualizar perfil financeiro |
| GET | `/api/profile` | Obter perfil do usuário |
| POST | `/api/transactions` | Registrar transação |
| GET | `/api/transactions` | Listar transações |
| DELETE | `/api/transactions/{id}` | Remover transação |
| POST | `/api/transactions/ingest` | Importar de API externa (virtual threads) |
| POST | `/api/investments` | Registrar investimento |
| GET | `/api/investments` | Listar investimentos |
| DELETE | `/api/investments/{id}` | Remover investimento |
| POST | `/api/optimization/run` | **Executar Knapsack DP** |
| GET | `/api/optimization/results` | Histórico de otimizações |
| GET | `/api/optimization/results/{id}` | Resultado específico |
| POST | `/api/ai/explain/{id}` | Explicar resultado via LLM + RAG |
| POST | `/api/ai/ask` | Q&A financeiro livre |

---

## Arquitetura

```
src/main/java/com/hackathon/financialoptimizer/
├── domain/          ← entidades puras + value objects (records, sealed) + ports
├── application/     ← use cases (orquestração) + algoritmo knapsack + strategies
├── infrastructure/  ← JPA, adapters, segurança JWT, Spring AI, DummyJson client
└── presentation/    ← controllers REST, DTOs (records), exception handler
```

**Design Patterns utilizados:**
- **Strategy** — `MaximizeRoiStrategy`, `MinimizeRiskStrategy`, `BalancedStrategy`
- **Factory** — `OptimizationStrategyFactory` (switch expression sobre enum)
- **Builder** — `OptimizationContext.Builder` (contexto do algoritmo)
- **Ports & Adapters** — isolamento da infraestrutura via interfaces de domínio

**Recursos Java 21:**
- `record` — DTOs, value objects, `KnapsackResult`, `OptimizationItem` subtypes
- `sealed interface` — `RiskTolerance` (Low/Medium/High), `OptimizationItem` (ExpenseItem/InvestmentItem)
- `switch expression` — mapeamento de estratégias, categorias, tolerância a risco
- **Virtual threads** — `Executors.newVirtualThreadPerTaskExecutor()` na ingestão paralela do DummyJson
- **Text blocks** — prompts do LLM, contexto RAG

---

## Algoritmo Knapsack DP

O core técnico do sistema é o **problema da mochila 0/1** com programação dinâmica:

```
Entrada: lista de OptimizationItem (ExpenseItem | InvestmentItem) + budget
Saída:   subconjunto de itens que maximiza o valor total dentro do budget

dp[i][w] = max valor usando i primeiros itens com capacidade w
Complexidade: O(n × W)  onde W = budget / 10 (discretizado em R$10)
```

- `ExpenseItem`: weight = valor a economizar, value = `(10 - utilityScore) × reduction / 100`
- `InvestmentItem`: weight = `requiredAmount`, value = `expectedRoi × priorityScore / 10`

---

## RAG (Retrieval-Augmented Generation)

8 regras de negócio financeiras são persistidas no banco na inicialização (`DataInitializer`). Ao chamar `/api/ai/explain/{id}`:

1. As regras ativas são recuperadas do banco (`OptimizationRule`)
2. `RagContextBuilder` monta contexto com: perfil financeiro + itens selecionados + regras
3. O contexto é enviado ao LLM (claude-haiku-4.5) via Spring AI
4. A explicação é persistida em `optimization_results.llm_explanation` (cache — segunda chamada retorna sem chamar LLM)
