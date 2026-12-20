package com.tahabellaoui.ebankbot.telegram;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class CreditMcpToolClient {

    private final ToolCallbackProvider toolCallbackProvider;
    private final ObjectMapper objectMapper;

    public CreditMcpToolClient(ToolCallbackProvider toolCallbackProvider, ObjectMapper objectMapper) {
        this.toolCallbackProvider = toolCallbackProvider;
        this.objectMapper = objectMapper;
    }

    public String bindTelegramAccount(String code, Long telegramChatId) {
        return callTool("bindTelegramAccount", Map.of(
                "code", code,
                "telegramChatId", telegramChatId));
    }

    public String submitCreditApplication(Long telegramChatId, BigDecimal amount, int durationMonths) {
        return callTool("submitCreditApplication", Map.of(
                "telegramChatId", telegramChatId,
                "amount", amount,
                "durationMonths", durationMonths));
    }

    public String getMyCreditApplications(Long telegramChatId) {
        return callTool("getMyCreditApplications", Map.of("telegramChatId", telegramChatId));
    }

    private String callTool(String requestedTool, Map<String, ?> arguments) {
        ToolCallback callback = findCallback(requestedTool);
        try {
            String result = callback.call(objectMapper.writeValueAsString(arguments));
            return extractText(result);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not encode arguments for MCP tool " + requestedTool, exception);
        }
    }

    private ToolCallback findCallback(String requestedTool) {
        for (ToolCallback callback : toolCallbackProvider.getToolCallbacks()) {
            ToolDefinition definition = callback.getToolDefinition();
            String name = definition.name();
            if (name.equals(requestedTool) || name.endsWith("_" + requestedTool)) {
                return callback;
            }
        }
        throw new IllegalStateException("MCP tool not available: " + requestedTool);
    }

    private String extractText(String result) {
        try {
            return extractText(objectMapper.readTree(result), result);
        } catch (JsonProcessingException ignored) {
            return result;
        }
    }

    private String extractText(JsonNode node, String fallback) {
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.hasNonNull("text")) {
                    return item.get("text").asText();
                }
                String extracted = extractText(item, null);
                if (extracted != null) {
                    return extracted;
                }
            }
        }
        if (node.isObject()) {
            if (node.hasNonNull("text")) {
                return node.get("text").asText();
            }
            if (node.has("content")) {
                return extractText(node.get("content"), fallback);
            }
        }
        return fallback;
    }
}
