package com.investai.analyzer.config;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;

@Configuration
@Slf4j
public class LangChain4jConfig {

    @Value("${openai.api-key}")
    private String openAiApiKey;

    @Value("${openai.chat-model:gpt-4o-mini}")
    private String chatModel;

    @Value("${openai.embedding-model:text-embedding-3-small}")
    private String embeddingModel;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${spring.datasource.username}")
    private String datasourceUsername;

    @Value("${spring.datasource.password}")
    private String datasourcePassword;

    @Value("${app.knowledge-base.path:classpath:knowledge-base}")
    private String knowledgeBasePath;

    private final ResourceLoader resourceLoader;

    public LangChain4jConfig(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    // -------------------------------------------------------------------------
    // Core LLM bean
    // -------------------------------------------------------------------------

    @Bean
    public ChatModel chatLanguageModel() {
        return OpenAiChatModel.builder()
            .apiKey(openAiApiKey)
            .modelName(chatModel)
            .temperature(0.3)
            .maxTokens(2048)
            .build();
    }

    // -------------------------------------------------------------------------
    // Embedding model
    // -------------------------------------------------------------------------

    @Bean
    public EmbeddingModel embeddingModel() {
        return OpenAiEmbeddingModel.builder()
            .apiKey(openAiApiKey)
            .modelName(embeddingModel)
            .build();
    }

    // -------------------------------------------------------------------------
    // PgVector embedding store  (table is auto-created on first run)
    // -------------------------------------------------------------------------

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        // Parse jdbc URL: jdbc:postgresql://host:port/dbname
        String[] parts = datasourceUrl.replace("jdbc:postgresql://", "").split("/");
        String[] hostPort = parts[0].split(":");
        String host = hostPort[0];
        int port = hostPort.length > 1 ? Integer.parseInt(hostPort[1]) : 5432;
        String db = parts[1];

        return PgVectorEmbeddingStore.builder()
            .host(host)
            .port(port)
            .database(db)
            .user(datasourceUsername)
            .password(datasourcePassword)
            .table("investment_embeddings")
            .dimension(1536)          // text-embedding-3-small dimension
            .createTable(true)
            .dropTableFirst(false)
            .build();
    }

    // -------------------------------------------------------------------------
    // RAG retriever
    // -------------------------------------------------------------------------

    @Bean
    public ContentRetriever contentRetriever(EmbeddingStore<TextSegment> embeddingStore,
                                              EmbeddingModel embeddingModel) {
        return EmbeddingStoreContentRetriever.builder()
            .embeddingStore(embeddingStore)
            .embeddingModel(embeddingModel)
            .maxResults(5)
            .minScore(0.6)
            .build();
    }

    // -------------------------------------------------------------------------
    // Chat memory factory (per-conversation)
    // -------------------------------------------------------------------------

    @Bean
    public MessageWindowChatMemory.Builder chatMemoryBuilder() {
        return MessageWindowChatMemory.builder().maxMessages(20);
    }

    // -------------------------------------------------------------------------
    // Knowledge base ingestion – runs once at startup
    // -------------------------------------------------------------------------

    @PostConstruct
    public void ingestKnowledgeBase() {
        try {
            Path kbPath = resolveKnowledgeBasePath();
            if (!Files.exists(kbPath)) {
                log.warn("Knowledge base path not found: {}. Skipping ingestion.", kbPath);
                return;
            }

            List<Document> documents = FileSystemDocumentLoader.loadDocumentsRecursively(kbPath);
            if (documents.isEmpty()) {
                log.info("No documents found in knowledge base. Skipping ingestion.");
                return;
            }

            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(500, 50))
                .embeddingModel(embeddingModel())
                .embeddingStore(embeddingStore())
                .build();

            ingestor.ingest(documents);
            log.info("Ingested {} knowledge base documents into pgvector store.", documents.size());
        } catch (Exception e) {
            log.error("Knowledge base ingestion failed (non-fatal): {}", e.getMessage());
        }
    }

    private Path resolveKnowledgeBasePath() throws IOException {
        if (knowledgeBasePath.startsWith("classpath:")) {
            String cp = knowledgeBasePath.substring("classpath:".length());
            return Paths.get(resourceLoader.getResource("classpath:" + cp).getURI());
        }
        return Paths.get(knowledgeBasePath);
    }
}
