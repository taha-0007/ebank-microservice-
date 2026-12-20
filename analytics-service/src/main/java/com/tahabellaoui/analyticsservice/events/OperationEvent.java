package com.tahabellaoui.analyticsservice.events;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OperationEvent(
        Long operationId,
        String accountId,
        OperationType type,
        BigDecimal amount,
        LocalDateTime timestamp) {
}
