package com.tahabellaoui.creditservice.dto;

public record CreditDashboard(long pending, long accepted, long rejected, double avgDecisionHours) {
}
