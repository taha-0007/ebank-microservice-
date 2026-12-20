package com.tahabellaoui.ebankservice.dto;

import com.tahabellaoui.ebankservice.entities.OperationType;

import java.math.BigDecimal;

public record CreateOperationRequest(OperationType type, BigDecimal amount) {
}
