package com.tahabellaoui.creditservice.dto;

import com.tahabellaoui.creditservice.entities.CreditStatus;

public record DecisionRequest(CreditStatus status, String rejectionReason, String decidedBy) {
}
