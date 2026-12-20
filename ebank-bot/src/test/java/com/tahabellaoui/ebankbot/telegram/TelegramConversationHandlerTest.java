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

    private static final String BINDING_REQUIRED =
            "Compte Telegram non lié. Utilisez /bind <code> depuis votre espace E-Bank Angular.";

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

    @Test
    void statusWithoutBindingPromptsTheUserToLinkTheirAccount() {
        when(mcpTools.getMyCreditApplications(7001L)).thenReturn(BINDING_REQUIRED);

        String response = handler.handle(7001L, "/status");

        assertTrue(response.contains("/bind <code>"));
        verify(mcpTools).getMyCreditApplications(7001L);
    }

    @Test
    void statusShowsApplicationsReturnedForTheCurrentTelegramChat() {
        when(mcpTools.getMyCreditApplications(7001L)).thenReturn(
                "CR-2026-OWN1 | 12 000 | 24 mois | PENDING | TELEGRAM\n"
                        + "CR-2026-OWN2 | 8 000 | 12 mois | ACCEPTED | ANGULAR");

        String response = handler.handle(7001L, "/status");

        assertTrue(response.contains("CR-2026-OWN1"));
        assertTrue(response.contains("CR-2026-OWN2"));
        verify(mcpTools).getMyCreditApplications(7001L);
    }
}
