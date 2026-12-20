package com.tahabellaoui.ebankbot.telegram;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

@Service
public class TelegramConversationHandler {

    private static final Pattern BIND_COMMAND = Pattern.compile("^/bind\\s+(\\d{6})$", Pattern.CASE_INSENSITIVE);
    private static final Pattern BIND_CODE = Pattern.compile("^\\d{6}$");
    private static final Pattern AMOUNT = Pattern.compile("^\\d{1,12}(?:[.,]\\d{1,2})?$");
    private static final Pattern DURATION = Pattern.compile("^\\d{1,3}$");

    private final CreditMcpToolClient creditMcpToolClient;
    // In-memory sessions are intentionally simple for development; persist these when bot state must survive restarts.
    private final ConcurrentMap<Long, TelegramSession> sessions = new ConcurrentHashMap<>();

    public TelegramConversationHandler(CreditMcpToolClient creditMcpToolClient) {
        this.creditMcpToolClient = creditMcpToolClient;
    }

    public String handle(Long chatId, String message) {
        if (chatId == null || chatId <= 0) {
            return "Identifiant de conversation Telegram invalide.";
        }
        if (message == null || message.isBlank()) {
            return "Envoyez un message ou /credit pour commencer.";
        }

        String text = message.trim();
        TelegramSession session = sessions.computeIfAbsent(chatId, ignored -> new TelegramSession());
        synchronized (session) {
            return handleMessage(chatId, text, session);
        }
    }

    private String handleMessage(Long chatId, String text, TelegramSession session) {
        String normalized = normalize(text);
        if (normalized.equals("/cancel") || normalized.equals("/annuler")) {
            session.reset();
            return "Échange annulé.";
        }

        MatcherResult binding = bindingCode(text);
        if (binding.matched()) {
            session.reset();
            try {
                return creditMcpToolClient.bindTelegramAccount(binding.code(), chatId);
            } catch (RuntimeException exception) {
                return "Association impossible : " + safeMessage(exception);
            }
        }

        if (normalized.equals("/status") || containsStatusRequest(normalized)) {
            try {
                return creditMcpToolClient.getMyCreditApplications(chatId);
            } catch (RuntimeException exception) {
                return "Impossible de consulter vos demandes : " + safeMessage(exception);
            }
        }

        if (normalized.equals("/credit") || containsCreditRequest(normalized)) {
            session.reset();
            session.setState(TelegramConversationState.AWAITING_AMOUNT);
            return "Quel montant souhaitez-vous emprunter ? Saisissez un montant positif.";
        }

        return switch (session.getState()) {
            case IDLE -> "Pour commencer une demande, envoyez /credit. Pour associer votre compte, envoyez /bind <code>.";
            case AWAITING_AMOUNT -> receiveAmount(text, session);
            case AWAITING_DURATION -> receiveDuration(text, session);
            case AWAITING_CONFIRMATION -> confirmOrCancel(chatId, normalized, session);
        };
    }

    private String receiveAmount(String text, TelegramSession session) {
        String amountText = text.replace(',', '.');
        if (!AMOUNT.matcher(amountText).matches()) {
            return "Montant invalide. Saisissez un nombre positif, par exemple 12000 ou 12000,50.";
        }
        BigDecimal amount = new BigDecimal(amountText);
        if (amount.signum() <= 0) {
            return "Le montant doit être supérieur à zéro. Saisissez le montant souhaité.";
        }
        session.setAmount(amount);
        session.setState(TelegramConversationState.AWAITING_DURATION);
        return "Sur combien de mois souhaitez-vous rembourser le crédit ?";
    }

    private String receiveDuration(String text, TelegramSession session) {
        if (!DURATION.matcher(text).matches()) {
            return "Durée invalide. Saisissez un nombre entier de mois supérieur à zéro.";
        }
        int durationMonths = Integer.parseInt(text);
        if (durationMonths <= 0) {
            return "La durée doit être supérieure à zéro. Saisissez le nombre de mois.";
        }
        session.setDurationMonths(durationMonths);
        session.setState(TelegramConversationState.AWAITING_CONFIRMATION);
        return "Récapitulatif : montant " + formatAmount(session.getAmount()) + ", durée "
                + durationMonths + " mois. Répondez « confirmer » pour valider ou « annuler » pour abandonner.";
    }

    private String confirmOrCancel(Long chatId, String normalized, TelegramSession session) {
        if (isConfirmation(normalized)) {
            BigDecimal amount = session.getAmount();
            Integer durationMonths = session.getDurationMonths();
            try {
                String reference = creditMcpToolClient.submitCreditApplication(chatId, amount, durationMonths);
                session.reset();
                return "Demande enregistrée. Votre référence est " + reference + ".";
            } catch (RuntimeException exception) {
                session.reset();
                return "La demande n'a pas pu être enregistrée : " + safeMessage(exception);
            }
        }
        if (isCancellation(normalized)) {
            session.reset();
            return "Demande annulée. Aucune demande de crédit n'a été créée.";
        }
        return "Pour continuer, répondez explicitement « confirmer » ou « annuler ».";
    }

    private MatcherResult bindingCode(String text) {
        var commandMatcher = BIND_COMMAND.matcher(text);
        if (commandMatcher.matches()) {
            return new MatcherResult(true, commandMatcher.group(1));
        }
        if (BIND_CODE.matcher(text).matches()) {
            return new MatcherResult(true, text);
        }
        return new MatcherResult(false, null);
    }

    private boolean containsCreditRequest(String normalized) {
        return normalized.contains("demande de credit");
    }

    private boolean containsStatusRequest(String normalized) {
        return normalized.contains("mes demandes")
                || normalized.contains("statut")
                || normalized.contains("suivi");
    }

    private boolean isConfirmation(String normalized) {
        return normalized.matches("^(?=.*\\b(oui|ok|confirmer|confirme|d accord)\\b)"
                + "(?!.*\\b(non|annuler|annule|abandonner|pas)\\b).*$");
    }

    private boolean isCancellation(String normalized) {
        return normalized.matches(".*\\b(non|annuler|annule|abandonner)\\b.*");
    }

    private String normalize(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[.!?]+$", "")
                .trim();
        return normalized.replaceAll("\\s+", " ");
    }

    private String formatAmount(BigDecimal amount) {
        return NumberFormat.getNumberInstance(Locale.FRANCE).format(amount);
    }

    private String safeMessage(RuntimeException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "veuillez réessayer plus tard" : message;
    }

    private record MatcherResult(boolean matched, String code) {
    }
}
