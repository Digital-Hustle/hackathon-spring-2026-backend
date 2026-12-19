package com.hustle.rag_workspace_ms.service.domain.impl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustle.rag_workspace_ms.dto.response.ChatCompletionRs;
import com.hustle.rag_workspace_ms.gateway.impl.AiGatewayImpl;
import com.hustle.rag_workspace_ms.model.RagQueryRequest;
import com.hustle.rag_workspace_ms.model.RagQueryResponse;
import com.hustle.rag_workspace_ms.repository.VectorStoreRepository;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RagServiceComponentsTest {

    private final ObjectMapper json = new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void runsCompiledRagPipelineAgainstRealLocalPostgresAndOllama() {
        String dbUrl = System.getenv("OBCIDIAN_TEST_JDBC_URL");
        String modelUrl = System.getenv("OBCIDIAN_TEST_OLLAMA_URL");
        Assumptions.assumeTrue(dbUrl != null && modelUrl != null, "Set loopback URLs for real service test");
        assertEquals("127.0.0.1", URI.create(modelUrl).getHost());
        assertTrue(dbUrl.startsWith("jdbc:postgresql://127.0.0.1:"));
        SingleConnectionDataSource ds = new SingleConnectionDataSource(dbUrl,
                System.getenv("OBCIDIAN_TEST_DB_USER"), System.getenv("OBCIDIAN_TEST_DB_PASSWORD"), true);
        try {
            JdbcTemplate jdbc = new JdbcTemplate(ds);
            jdbc.execute("CREATE TEMP TABLE documents_meta (id uuid, workspace_id uuid, active boolean, status text)");
            jdbc.execute("CREATE TEMP TABLE vector_store (id uuid, workspace_id uuid, "
                    + "content text, metadata jsonb, embedding vector(1024))");
            EmbeddingModel embeddings = new EmbeddingModel() {
                @Override
                public EmbeddingResponse call(EmbeddingRequest request) {
                    var vectors = new ArrayList<Embedding>();
                    for (String text : request.getInstructions()) {
                        JsonNode result = callOllama(modelUrl, "/api/embeddings",
                                Map.of("model", "mxbai-embed-large", "prompt", text));
                        JsonNode numbers = result.path("embedding");
                        assertEquals(1024, numbers.size());
                        float[] vector = new float[numbers.size()];
                        for (int i = 0; i < vector.length; i++) {
                            vector[i] = (float) numbers.path(i).asDouble();
                            assertTrue(Float.isFinite(vector[i]));
                        }
                        vectors.add(new Embedding(vector, vectors.size()));
                    }
                    return new EmbeddingResponse(vectors);
                }

                @Override
                public float[] embed(Document document) {
                    return embed(document.getText());
                }
            };
            VectorStoreRepository repository = new VectorStoreRepository(jdbc, embeddings, json);
            UUID workspace = UUID.randomUUID();
            UUID doc = UUID.randomUUID();
            String context = "The verification word for this workspace is raspberry.";
            jdbc.update("INSERT INTO documents_meta (id, workspace_id, active, status) VALUES (?, ?, true, 'PROCESSED')",
                    doc, workspace);
            repository.saveChunk(UUID.randomUUID(), workspace, context, Map.of("documentId", doc.toString()),
                    embeddings.embed(context));
            AiGatewayImpl gateway = new AiGatewayImpl(request -> {
                JsonNode reply = callOllama(modelUrl, "/v1/chat/completions", request);
                return json.convertValue(reply, ChatCompletionRs.class);
            }, "qwen2:0.5b");
            RagService rag = new RagService(embeddings, new VectorSearchService(repository), new LlmService(gateway));
            RagQueryResponse answer = rag.query(new RagQueryRequest(workspace,
                    "What is the verification word? Give a short answer.", 2, 1));
            assertEquals(1, answer.totalFound());
            assertEquals(context, answer.sources().getFirst().content());
            assertTrue(answer.answer() != null && !answer.answer().isBlank());
            assertTrue(!answer.answer().contains("[Заглушка]"));
        } finally {
            ds.destroy();
        }
    }

    private JsonNode callOllama(String base, String resource, Object payload) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(base).resolve(resource))
                    .timeout(Duration.ofSeconds(60)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
            HttpResponse<String> reply = http.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, reply.statusCode());
            return json.readTree(reply.body());
        } catch (IOException e) {
            throw new IllegalStateException("Local Ollama request failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Local Ollama request interrupted", e);
        }
    }
}
