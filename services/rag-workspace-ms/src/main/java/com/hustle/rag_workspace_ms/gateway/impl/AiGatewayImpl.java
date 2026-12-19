package com.hustle.rag_workspace_ms.gateway.impl;

import com.hustle.rag_workspace_ms.client.AiClient;
import com.hustle.rag_workspace_ms.dto.AiMessageDto;
import com.hustle.rag_workspace_ms.dto.request.ChatCompletionRq;
import com.hustle.rag_workspace_ms.dto.response.ChatCompletionRs;
import com.hustle.rag_workspace_ms.gateway.AiGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AiGatewayImpl implements AiGateway {

    private final AiClient aiFeignClient;
    private final String model;

    public AiGatewayImpl(AiClient aiFeignClient, @Value("${app.ai-api.model:gpt-oss-20b}") String model) {
        this.aiFeignClient = aiFeignClient;
        this.model = model;
    }

    @Override
    public String sendMessageToModel(String chatMessages) {

        AiMessageDto aiMessageDto = AiMessageDto.builder()
                .role("user")
                .content(chatMessages)
                .build();

        ChatCompletionRq chatCompletionRq = ChatCompletionRq.builder()
                .model(model)
                .messages(List.of(aiMessageDto))
                .build();

        ChatCompletionRs response = aiFeignClient.completions(chatCompletionRq);
        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().getFirst() == null) {
            throw new IllegalStateException("AI provider returned no chat choices");
        }
        AiMessageDto aiMessage = response.choices().getFirst().message();
        if (aiMessage == null || aiMessage.content() == null || aiMessage.content().isBlank()) {
            throw new IllegalStateException("AI provider returned an empty chat answer");
        }
        return aiMessage.content();
    }
}
