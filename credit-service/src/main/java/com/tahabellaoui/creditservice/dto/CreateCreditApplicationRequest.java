package com.tahabellaoui.creditservice.dto;

import java.math.BigDecimal;

public record CreateCreditApplicationRequest(BigDecimal amount, Integer durationMonths) {
}
