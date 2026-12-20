package com.tahabellaoui.creditservice.services;

import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.entities.CreditStatus;
import com.tahabellaoui.creditservice.entities.TelegramBindCode;
import com.tahabellaoui.creditservice.entities.TelegramBinding;
import com.tahabellaoui.creditservice.repositories.TelegramBindCodeRepository;
import com.tahabellaoui.creditservice.repositories.TelegramBindingRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class CreditMcpTools {

    private static final DateTimeFormatter APPLICATION_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TelegramBindingRepository bindingRepository;
    private final TelegramBindCodeRepository bindCodeRepository;
    private final CreditApplicationService creditApplicationService;

    public CreditMcpTools(TelegramBindingRepository bindingRepository,
                         TelegramBindCodeRepository bindCodeRepository,
                         CreditApplicationService creditApplicationService) {
        this.bindingRepository = bindingRepository;
        this.bindCodeRepository = bindCodeRepository;
        this.creditApplicationService = creditApplicationService;
    }

    @McpTool(description = "Bind a Telegram chat to the E-Bank customer who generated the one-time binding code")
    @Transactional
    public String bindTelegramAccount(
            @McpToolParam(description = "Six-digit one-time binding code from the authenticated E-Bank session")
            String code,
            @McpToolParam(description = "Telegram chat id to bind")
            Long telegramChatId) {
        if (code == null || !code.matches("\\d{6}")) {
            throw new IllegalArgumentException("Binding code must contain exactly six digits");
        }
        if (telegramChatId == null || telegramChatId <= 0) {
            throw new IllegalArgumentException("telegramChatId must be positive");
        }

        TelegramBindCode bindCode = bindCodeRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Telegram binding code was not found"));
        if (bindCode.isUsed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Telegram binding code has already been used");
        }
        if (!bindCode.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Telegram binding code has expired");
        }

        String chatId = telegramChatId.toString();
        TelegramBinding binding = bindingRepository.findByTelegramChatId(chatId)
                .orElseGet(() -> new TelegramBinding(bindCode.getCustomerId(), chatId, LocalDateTime.now()));
        binding.setCustomerId(bindCode.getCustomerId());
        binding.setBoundAt(LocalDateTime.now());
        bindingRepository.save(binding);

        bindCode.setUsed(true);
        bindCodeRepository.save(bindCode);
        return "Telegram account linked successfully to customer " + bindCode.getCustomerId();
    }

    @McpTool(description = "Submit a credit application for a Telegram account already bound to a customer")
    public String submitCreditApplication(
            @McpToolParam(description = "Telegram chat id bound to the customer")
            Long telegramChatId,
            @McpToolParam(description = "Requested credit amount")
            BigDecimal amount,
            @McpToolParam(description = "Requested duration in months")
            Integer durationMonths) {
        if (telegramChatId == null || telegramChatId <= 0) {
            throw new IllegalArgumentException("telegramChatId must be positive");
        }

        TelegramBinding binding = bindingRepository.findByTelegramChatId(telegramChatId.toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Telegram account is not linked. Use /bind <code> first."));

        CreditApplication application = creditApplicationService.create(binding.getCustomerId(), amount,
                durationMonths, CreditChannel.TELEGRAM);
        return application.getReference();
    }

    @McpTool(description = "List credit applications belonging to a linked Telegram account")
    @Transactional(readOnly = true)
    public String getMyCreditApplications(
            @McpToolParam(description = "Telegram chat id bound to the customer")
            Long telegramChatId) {
        if (telegramChatId == null || telegramChatId <= 0) {
            throw new IllegalArgumentException("telegramChatId must be positive");
        }

        TelegramBinding binding = bindingRepository.findByTelegramChatId(telegramChatId.toString())
                .orElse(null);
        if (binding == null) {
            return "Compte Telegram non lié. Utilisez /bind <code> depuis votre espace E-Bank Angular.";
        }

        List<CreditApplication> applications =
                creditApplicationService.findMy(binding.getCustomerId());
        if (applications.isEmpty()) {
            return "Aucune demande de crédit enregistrée.";
        }

        NumberFormat amountFormat = NumberFormat.getNumberInstance(Locale.FRANCE);
        StringBuilder response = new StringBuilder();
        for (CreditApplication application : applications) {
            if (!response.isEmpty()) {
                response.append('\n');
            }
            response.append(application.getReference())
                    .append(" | Montant : ").append(amountFormat.format(application.getAmount()))
                    .append(" | Durée : ").append(application.getDurationMonths()).append(" mois")
                    .append(" | Statut : ").append(application.getStatus())
                    .append(" | Canal : ").append(application.getChannel())
                    .append(" | Déposée le : ").append(application.getCreatedAt().format(APPLICATION_DATE_FORMAT));
            if (application.getStatus() == CreditStatus.REJECTED
                    && application.getRejectionReason() != null
                    && !application.getRejectionReason().isBlank()) {
                response.append(" | Motif : ").append(application.getRejectionReason());
            }
        }
        return response.toString();
    }
}
