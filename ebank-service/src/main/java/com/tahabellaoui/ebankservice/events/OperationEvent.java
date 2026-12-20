package com.tahabellaoui.ebankservice.events;

import com.tahabellaoui.ebankservice.entities.OperationType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OperationEvent(
        Long operationId,
        String accountId,
        OperationType type,
        BigDecimal amount,
        LocalDateTime timestamp) {
}
