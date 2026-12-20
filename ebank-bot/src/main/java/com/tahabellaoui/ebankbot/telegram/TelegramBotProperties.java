package com.tahabellaoui.ebankbot.telegram;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "telegram.bot")
public record TelegramBotProperties(String token, String username) {

    public boolean isConfigured() {
        return token != null && !token.isBlank();
    }
}
