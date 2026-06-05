-- Enable pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;

-- User profiles
CREATE TABLE IF NOT EXISTS user_profiles (
    id                      BIGSERIAL PRIMARY KEY,
    email                   VARCHAR(255) NOT NULL UNIQUE,
    name                    VARCHAR(255) NOT NULL,
    age                     INTEGER,
    risk_profile            VARCHAR(50),
    investment_horizon_years INTEGER,
    monthly_income          NUMERIC(15, 2),
    monthly_expenses        NUMERIC(15, 2),
    total_savings           NUMERIC(15, 2),
    investable_surplus      NUMERIC(15, 2),
    created_at              TIMESTAMP DEFAULT NOW(),
    updated_at              TIMESTAMP DEFAULT NOW()
);

-- Bank accounts
CREATE TABLE IF NOT EXISTS bank_accounts (
    id              BIGSERIAL PRIMARY KEY,
    user_profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    account_name    VARCHAR(255) NOT NULL,
    bank_name       VARCHAR(255),
    account_type    VARCHAR(50),
    current_balance NUMERIC(15, 2) DEFAULT 0,
    currency        CHAR(3)       DEFAULT 'USD',
    uploaded_at     TIMESTAMP     DEFAULT NOW()
);

-- Transactions
CREATE TABLE IF NOT EXISTS transactions (
    id               BIGSERIAL PRIMARY KEY,
    bank_account_id  BIGINT        NOT NULL REFERENCES bank_accounts(id) ON DELETE CASCADE,
    transaction_date DATE          NOT NULL,
    description      VARCHAR(500)  NOT NULL,
    amount           NUMERIC(15,2) NOT NULL,
    transaction_type VARCHAR(10)   NOT NULL CHECK (transaction_type IN ('CREDIT','DEBIT')),
    category         VARCHAR(100),
    balance_after    NUMERIC(15,2)
);

CREATE INDEX IF NOT EXISTS idx_transactions_account_id    ON transactions(bank_account_id);
CREATE INDEX IF NOT EXISTS idx_transactions_date          ON transactions(transaction_date);
CREATE INDEX IF NOT EXISTS idx_transactions_category      ON transactions(category);

-- Portfolio recommendations
CREATE TABLE IF NOT EXISTS portfolio_recommendations (
    id                     BIGSERIAL PRIMARY KEY,
    user_profile_id        BIGINT        NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    total_investable_amount NUMERIC(15,2),
    risk_profile           VARCHAR(50),
    investment_horizon_years INTEGER,
    ai_summary             TEXT,
    projected_value_1yr    NUMERIC(15,2),
    projected_value_3yr    NUMERIC(15,2),
    projected_value_5yr    NUMERIC(15,2),
    projected_value_10yr   NUMERIC(15,2),
    created_at             TIMESTAMP DEFAULT NOW()
);

-- Portfolio allocations (child of recommendation)
CREATE TABLE IF NOT EXISTS portfolio_allocations (
    id                       BIGSERIAL PRIMARY KEY,
    recommendation_id        BIGINT         NOT NULL REFERENCES portfolio_recommendations(id) ON DELETE CASCADE,
    investment_type          VARCHAR(50)    NOT NULL,
    allocation_percentage    NUMERIC(5,2),
    allocated_amount         NUMERIC(15,2),
    suggested_instruments    TEXT,           -- JSON array
    expected_annual_return_pct NUMERIC(5,2),
    rationale                VARCHAR(1000)
);

-- pgvector embedding table (auto-created by LangChain4j PgVectorEmbeddingStore,
-- but we pre-create here for schema visibility)
CREATE TABLE IF NOT EXISTS investment_embeddings (
    id        UUID         PRIMARY KEY,
    embedding vector(1536),
    text      TEXT,
    metadata  JSONB
);

CREATE INDEX IF NOT EXISTS idx_investment_embeddings_embedding
    ON investment_embeddings USING ivfflat (embedding vector_cosine_ops)
    WITH (lists = 100);
