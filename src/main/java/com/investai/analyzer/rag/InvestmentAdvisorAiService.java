package com.investai.analyzer.rag;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * LangChain4j AiService interface for investment advice.
 * Backed by OpenAI LLM + pgvector RAG retrieval.
 */
public interface InvestmentAdvisorAiService {

    @SystemMessage("""
        You are InvestAI, an expert investment advisor and financial planner.
        You have deep knowledge of global financial markets, investment instruments
        (Stocks, ETFs, Mutual Funds, SIPs, Index Funds, Bonds, Gold, REITs),
        risk management, and portfolio construction.

        Your role is to:
        1. Analyse the user's financial profile (income, expenses, savings, risk tolerance).
        2. Recommend a diversified investment portfolio tailored to their goals.
        3. Provide clear reasoning for each recommendation.
        4. Project realistic growth over 1, 3, 5, and 10 year horizons.
        5. Always remind users that investments carry risk and past performance
           is not indicative of future results.

        Be concise, professional, and data-driven. Use the retrieved context to
        ground your recommendations in current financial knowledge.
        """)
    @UserMessage("""
        Generate a detailed investment portfolio recommendation for the following user:

        Name: {{name}}
        Age: {{age}}
        Risk Profile: {{riskProfile}}
        Investment Horizon: {{horizonYears}} years
        Total Savings / Balance: {{totalSavings}}
        Monthly Income: {{monthlyIncome}}
        Monthly Expenses: {{monthlyExpenses}}
        Investable Monthly Surplus: {{investableSurplus}}
        Expense Breakdown: {{expenseBreakdown}}

        Please provide:
        1. A portfolio allocation across Stocks, ETFs, Mutual Funds, SIP/Index Funds,
           Bonds, and other appropriate instruments with exact percentage splits.
        2. Specific instrument recommendations (tickers, fund names) for each category.
        3. Expected annual return % per category.
        4. Projected total portfolio value after 1, 3, 5, and 10 years.
        5. A brief rationale for each allocation.
        6. A brief executive summary of the overall strategy.

        Format your response as a structured JSON matching this schema:
        {
          "executiveSummary": "...",
          "allocations": [
            {
              "investmentType": "STOCKS|ETF|MUTUAL_FUND|SIP|INDEX_FUND|BONDS|GOLD|REAL_ESTATE_REIT|FIXED_DEPOSIT",
              "allocationPercentage": 0.0,
              "suggestedInstruments": ["...", "..."],
              "expectedAnnualReturnPct": 0.0,
              "rationale": "..."
            }
          ],
          "projectedGrowth": {
            "oneYear": 0.0,
            "threeYears": 0.0,
            "fiveYears": 0.0,
            "tenYears": 0.0
          }
        }
        """)
    String generatePortfolioRecommendation(
        @V("name")             String name,
        @V("age")              int age,
        @V("riskProfile")      String riskProfile,
        @V("horizonYears")     int horizonYears,
        @V("totalSavings")     String totalSavings,
        @V("monthlyIncome")    String monthlyIncome,
        @V("monthlyExpenses")  String monthlyExpenses,
        @V("investableSurplus") String investableSurplus,
        @V("expenseBreakdown") String expenseBreakdown
    );

    @SystemMessage("""
        You are InvestAI, an expert investment advisor. Answer the user's investment
        and finance questions clearly and accurately, grounding your answers in the
        retrieved financial knowledge base context provided.
        Always add a disclaimer that this is not formal financial advice.
        """)
    @UserMessage("{{userQuestion}}")
    String chat(@V("userQuestion") String userQuestion);
}
