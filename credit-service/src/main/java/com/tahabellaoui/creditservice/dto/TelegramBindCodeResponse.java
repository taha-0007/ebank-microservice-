package com.tahabellaoui.creditservice.dto;

import java.time.LocalDateTime;

public record TelegramBindCodeResponse(String code, LocalDateTime expiresAt) {
}
