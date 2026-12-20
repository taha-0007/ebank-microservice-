package com.tahabellaoui.ebankbot.telegram;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TelegramConversationHandlerTest {

    private CreditMcpToolClient mcpTools;
    private TelegramConversationHandler handler;

    @BeforeEach
    void setUp() {
        mcpTools = mock(CreditMcpToolClient.class);
        handler = new TelegramConversationHandler(mcpTools);
    }

    @Test
    void doesNotSubmitBeforeExplicitConfirmationAndCancellationCreatesNothing() {
        handler.handle(7001L, "/credit");
        handler.handle(7001L, "12000");
        String recap = handler.handle(7001L, "24");

        assertTrue(recap.contains("confirmer"));
        verify(mcpTools, never()).submitCreditApplication(7001L, new BigDecimal("12000"), 24);

        String cancelled = handler.handle(7001L, "annuler");

        assertTrue(cancelled.contains("Aucune demande"));
        verify(mcpTools, never()).submitCreditApplication(7001L, new BigDecimal("12000"), 24);
    }

    @Test
    void submitsOnlyAfterConfirmationAndReturnsReference() {
        when(mcpTools.submitCreditApplication(7001L, new BigDecimal("12000"), 24))
                .thenReturn("CR-2026-A1B2");
        handler.handle(7001L, "demande de crédit");
        handler.handle(7001L, "12000");
        handler.handle(7001L, "24");

        String response = handler.handle(7001L, "Je confirme !");

        assertTrue(response.contains("CR-2026-A1B2"));
        verify(mcpTools).submitCreditApplication(7001L, new BigDecimal("12000"), 24);
    }
}
