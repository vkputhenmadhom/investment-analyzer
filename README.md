# InvestAI — AI-Powered Investment Analyzer

A Spring Boot 4 + LangChain4j application that analyses a user's bank statement data and generates diversified, AI-driven investment portfolio recommendations using OpenAI GPT-4o-mini and a pgvector RAG knowledge base.

---

## Architecture

```
CSV Upload → CsvIngestionService → Postgres (transactions)
                                         ↓
                               FinancialSummary (income, expenses, savings)
                                         ↓
                         InvestmentAnalyzerService
                                         ↓
                    InvestmentAdvisorAiService (LangChain4j AiService)
                           ↙                    ↘
               OpenAI GPT-4o-mini          pgvector RAG
               (reasoning + JSON)     (financial knowledge base)
                                         ↓
                         PortfolioRecommendation (persisted)
                         → Stocks, ETFs, Mutual Funds, SIPs,
                           Index Funds, Bonds, Gold, REITs
                         → Projected growth: 1yr / 3yr / 5yr / 10yr
```

## Tech Stack

| Layer             | Technology                          |
|-------------------|-------------------------------------|
| Framework         | Spring Boot 4.0.5, Java 21, Gradle  |
| AI / LLM          | OpenAI GPT-4o-mini via LangChain4j  |
| Embeddings        | OpenAI text-embedding-3-small       |
| Vector DB         | PostgreSQL + pgvector               |
| RAG               | LangChain4j EmbeddingStoreRetriever |
| DB Migrations     | Flyway                              |
| CSV Parsing       | OpenCSV                             |
| API Docs          | SpringDoc OpenAPI / Swagger UI      |

---

## Quick Start

### Prerequisites
- Java 21
- Docker & Docker Compose
- OpenAI API key

### 1. Start Postgres with pgvector
```bash
docker-compose up postgres -d
```

### 2. Set your OpenAI API key
```bash
export OPENAI_API_KEY=sk-...
```

### 3. Run the application
```bash
gradle bootRun
```

Or with Docker Compose (builds and runs everything):
```bash
OPENAI_API_KEY=sk-... docker-compose up --build
```

Swagger UI: http://localhost:8080/swagger-ui.html

---

## API Workflow

### Step 1 — Create a user profile
```bash
POST /api/v1/users
{
  "email": "john@example.com",
  "name": "John Doe",
  "age": 32,
  "riskProfile": "MODERATE",       # CONSERVATIVE | MODERATE | AGGRESSIVE
  "investmentHorizonYears": 7
}
```

### Step 2 — Upload bank statement CSV
```bash
POST /api/v1/bank-statements/upload
  ?userEmail=john@example.com
  &accountName=Main Checking
  &bankName=Chase
  --form file=@sample-bank-statement.csv
```

Expected CSV columns (auto-detected, flexible):
`Date, Description, Credit, Debit, Balance`
or `Date, Description, Amount, Type, Balance`

### Step 3 — Generate AI portfolio recommendation
```bash
POST /api/v1/analyze/portfolio?userEmail=john@example.com
```

Response includes:
- Executive summary
- Allocation breakdown (Stocks, ETFs, Mutual Funds, SIPs, Bonds, Gold, REITs…)
- Suggested instruments per category
- Expected annual return %
- Projected portfolio value at 1, 3, 5, and 10 years

### Step 4 — Ask follow-up questions (RAG chat)
```bash
POST /api/v1/analyze/chat
{
  "userEmail": "john@example.com",
  "message": "Should I prefer ETFs or Mutual Funds given my risk profile?",
  "conversationId": "optional-uuid-for-memory"
}
```

---

## CSV Format

The parser is flexible and auto-detects columns. Supported patterns:

**Split debit/credit columns:**
```
Date,Description,Credit,Debit,Balance
03/05/2024,Salary,8500.00,,53500.00
05/05/2024,Rent,,2200.00,51300.00
```

**Single amount + type column:**
```
Date,Description,Amount,Type,Balance
03/05/2024,Salary,8500.00,CREDIT,53500.00
05/05/2024,Rent,2200.00,DEBIT,51300.00
```

Supported date formats: `MM/dd/yyyy`, `dd/MM/yyyy`, `yyyy-MM-dd`, `dd-MM-yyyy`

---

## Knowledge Base

Place `.txt` or `.md` documents in `src/main/resources/knowledge-base/`.
They are automatically chunked (500 tokens, 50 overlap), embedded via OpenAI,
and stored in pgvector at startup. The RAG retriever surfaces the top-5 relevant
chunks for every LLM call.

Add your own research documents, market reports, or fund fact sheets here.

---

## Configuration

All settings in `src/main/resources/application.yml`:

```yaml
openai:
  api-key: ${OPENAI_API_KEY}
  chat-model: gpt-4o-mini          # swap for gpt-4o for higher quality
  embedding-model: text-embedding-3-small
```

---

## Investment Types Supported

`STOCKS` · `ETF` · `MUTUAL_FUND` · `SIP` · `INDEX_FUND` · `BONDS` · `GOLD` · `REAL_ESTATE_REIT` · `FIXED_DEPOSIT` · `CRYPTO`
