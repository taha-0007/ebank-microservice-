package com.tahabellaoui.creditservice.services;

import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.entities.TelegramBinding;
import com.tahabellaoui.creditservice.repositories.TelegramBindingRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
public class CreditMcpTools {

    private final TelegramBindingRepository bindingRepository;
    private final CreditApplicationService creditApplicationService;

    public CreditMcpTools(TelegramBindingRepository bindingRepository,
                         CreditApplicationService creditApplicationService) {
        this.bindingRepository = bindingRepository;
        this.creditApplicationService = creditApplicationService;
    }

    @McpTool(description = "Submit a credit application for a Telegram account already bound to a customer")
    public CreditApplication submitCreditApplication(
            @McpToolParam(description = "Telegram chat id bound to the customer")
            String telegramChatId,
            @McpToolParam(description = "Requested credit amount")
            BigDecimal amount,
            @McpToolParam(description = "Requested duration in months")
            Integer durationMonths) {
        if (telegramChatId == null || telegramChatId.isBlank()) {
            throw new IllegalArgumentException("telegramChatId is required");
        }

        TelegramBinding binding = bindingRepository.findByTelegramChatId(telegramChatId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Telegram account is not bound to a customer"));

        return creditApplicationService.create(binding.getCustomerId(), amount, durationMonths,
                CreditChannel.TELEGRAM);
    }
}
