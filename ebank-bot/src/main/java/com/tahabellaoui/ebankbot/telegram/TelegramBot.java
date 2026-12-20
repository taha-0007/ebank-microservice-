package com.tahabellaoui.ebankbot.telegram;

import tools.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class TelegramBot implements SmartLifecycle {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramBot.class);

    private final TelegramBotProperties properties;
    private final TelegramConversationHandler conversationHandler;
    private final RestClient restClient;
    private final AtomicBoolean running = new AtomicBoolean();
    private volatile Thread pollingThread;

    public TelegramBot(TelegramBotProperties properties, TelegramConversationHandler conversationHandler,
                      RestClient telegramRestClient) {
        this.properties = properties;
        this.conversationHandler = conversationHandler;
        this.restClient = telegramRestClient;
    }

    @Override
    public void start() {
        if (!properties.isConfigured()) {
            LOGGER.info("Telegram polling is disabled because TELEGRAM_BOT_TOKEN is not configured");
            return;
        }
        if (running.compareAndSet(false, true)) {
            pollingThread = new Thread(this::pollUpdates, "telegram-long-poll");
            pollingThread.setDaemon(true);
            pollingThread.start();
        }
    }

    @Override
    public void stop() {
        running.set(false);
        Thread thread = pollingThread;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public void stop(Runnable callback) {
        stop();
        callback.run();
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public boolean isAutoStartup() {
        return true;
    }

    private void pollUpdates() {
        long offset = 0;
        while (running.get()) {
            try {
                JsonNode response = restClient.get()
                        .uri(apiUri("getUpdates") + "?offset=" + offset
                                + "&timeout=25&allowed_updates=%5B%22message%22%5D")
                        .retrieve()
                        .body(JsonNode.class);
                if (response == null || !response.path("ok").asBoolean()) {
                    throw new IllegalStateException("Telegram getUpdates returned an unsuccessful response");
                }
                for (JsonNode update : response.path("result")) {
                    long updateId = update.path("update_id").asLong(-1);
                    if (updateId >= 0) {
                        offset = updateId + 1;
                    }
                    processUpdate(update);
                }
            } catch (RuntimeException exception) {
                if (running.get()) {
                    LOGGER.warn("Telegram polling failed; retrying shortly: {}", exception.getMessage());
                    pauseBeforeRetry();
                }
            }
        }
    }

    private void processUpdate(JsonNode update) {
        JsonNode message = update.path("message");
        JsonNode chat = message.path("chat");
        JsonNode text = message.path("text");
        if (!chat.hasNonNull("id") || !text.isTextual()) {
            return;
        }

        long chatId = chat.path("id").asLong();
        String response = conversationHandler.handle(chatId, text.asText());
        sendMessage(chatId, response);
    }

    private void sendMessage(long chatId, String text) {
        JsonNode response = restClient.post()
                .uri(apiUri("sendMessage"))
                .body(Map.of("chat_id", chatId, "text", text))
                .retrieve()
                .body(JsonNode.class);
        if (response == null || !response.path("ok").asBoolean()) {
            throw new IllegalStateException("Telegram sendMessage returned an unsuccessful response");
        }
    }

    private String apiUri(String method) {
        return "https://api.telegram.org/bot" + properties.token() + "/" + method;
    }

    private void pauseBeforeRetry() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
