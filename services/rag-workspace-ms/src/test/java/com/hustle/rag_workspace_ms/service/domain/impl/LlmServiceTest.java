package com.hustle.rag_workspace_ms.service.domain.impl;

import com.hustle.rag_workspace_ms.model.SearchResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class LlmServiceTest {

    @Test
    void returnsTheActualProviderAnswerForShortPrompts() {
        AtomicReference<String> request = new AtomicReference<>();
        LlmService llm = new LlmService(prompt -> {
            request.set(prompt);
            return "Ответ модели";
        });
        SearchResult chunk = new SearchResult(UUID.randomUUID(), "Данные", Map.of(), 0.9, 1);

        assertEquals("Ответ модели", llm.generateAnswer("Вопрос?", List.of(chunk)));
        assertTrue(request.get().contains("Данные"));
        assertTrue(request.get().contains("Вопрос?"));
    }

    @Test
    void answersWithoutCallingTheProviderWhenThereIsNoContext() {
        LlmService llm = new LlmService(prompt -> fail("No calls without evidence"));
        assertTrue(llm.generateAnswer("Вопрос?", List.of()).contains("нет подходящего контекста"));
    }
}
