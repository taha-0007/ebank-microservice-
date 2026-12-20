package com.tahabellaoui.ebankbot.telegram;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreditMcpToolClientTest {

    @Test
    void extractsReferenceFromMcpTextContent() {
        ToolCallbackProvider provider = mock(ToolCallbackProvider.class);
        ToolCallback callback = mock(ToolCallback.class);
        ToolDefinition definition = mock(ToolDefinition.class);
        when(provider.getToolCallbacks()).thenReturn(new ToolCallback[]{callback});
        when(callback.getToolDefinition()).thenReturn(definition);
        when(definition.name()).thenReturn("credit-service_submitCreditApplication");
        when(callback.call(anyString())).thenReturn(
                "{\"content\":[{\"type\":\"text\",\"text\":\"CR-2026-A1B2\"}],\"isError\":false}");

        CreditMcpToolClient client = new CreditMcpToolClient(provider, new ObjectMapper());

        assertEquals("CR-2026-A1B2", client.submitCreditApplication(7001L,
                new java.math.BigDecimal("12000"), 24));
    }
}
