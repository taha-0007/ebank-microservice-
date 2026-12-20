package com.tahabellaoui.ebankbot.telegram;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(TelegramBotProperties.class)
public class TelegramConfig {

    @Bean
    RestClient telegramRestClient(RestClient.Builder builder) {
        return builder.build();
    }
}
