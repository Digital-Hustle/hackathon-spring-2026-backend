package com.hustle.rag_workspace_ms.gateway.impl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustle.rag_workspace_ms.dto.AiMessageDto;
import com.hustle.rag_workspace_ms.dto.ChoiceDto;
import com.hustle.rag_workspace_ms.dto.response.ChatCompletionRs;
import com.hustle.rag_workspace_ms.model.SearchResult;
import com.hustle.rag_workspace_ms.service.domain.impl.LlmService;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiGatewayImplTest {

    private final ObjectMapper json = new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    @Test
    void emitsMessagesArrayAndReturnsAssistantContent() {
        AiGatewayImpl gateway = new AiGatewayImpl(request -> {
            JsonNode sent = json.valueToTree(request);
            assertTrue(sent.path("messages").isArray());
            assertEquals("user", sent.path("messages").path(0).path("role").asText());
            assertEquals("input", sent.path("messages").path(0).path("content").asText());
            assertEquals("local-model", sent.path("model").asText());
            return new ChatCompletionRs(List.of(new ChoiceDto(new AiMessageDto("assistant", "response"))));
        }, "local-model");
        assertEquals("response", gateway.sendMessageToModel("input"));
    }

    @Test
    void rejectsEmptyResponseWithoutInventingAnAnswer() {
        AiGatewayImpl gateway = new AiGatewayImpl(request -> new ChatCompletionRs(List.of()), "local-model");
        assertThrows(IllegalStateException.class, () -> gateway.sendMessageToModel("input"));
    }

    @Test
    void returnsNonemptyActualLocalOllamaModelAnswer() {
        String endpoint = System.getenv("OBCIDIAN_TEST_LOCAL_CHAT");
        Assumptions.assumeTrue(endpoint != null, "Set OBCIDIAN_TEST_LOCAL_CHAT to loopback Ollama");
        URI destination = URI.create(endpoint);
        assertEquals("127.0.0.1", destination.getHost(), "Smoke test uses only an isolated local model");
        String model = System.getenv("OBCIDIAN_TEST_LOCAL_CHAT_MODEL");
        assertNotNull(model);
        AiGatewayImpl gateway = new AiGatewayImpl(request -> {
            try {
                HttpRequest httpRequest = HttpRequest.newBuilder(destination).timeout(Duration.ofSeconds(60))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(request))).build();
                HttpResponse<String> reply = HttpClient.newHttpClient().send(httpRequest,
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, reply.statusCode());
                return json.readValue(reply.body(), ChatCompletionRs.class);
            } catch (IOException e) {
                throw new IllegalStateException("Local model request failed", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Local model request interrupted", e);
            }
        }, model);
        LlmService llm = new LlmService(gateway);
        String answer = llm.generateAnswer("What is the code word? Answer briefly.",
                List.of(new SearchResult(UUID.randomUUID(), "The code word is raspberry.", Map.of(), 0.9, 1)));
        assertTrue(answer != null && !answer.isBlank());
        assertTrue(!answer.contains("[Заглушка]"));
    }
}
