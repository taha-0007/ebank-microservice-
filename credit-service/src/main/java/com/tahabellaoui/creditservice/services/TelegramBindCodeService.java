package com.tahabellaoui.creditservice.services;

import com.tahabellaoui.creditservice.dto.TelegramBindCodeResponse;
import com.tahabellaoui.creditservice.entities.TelegramBindCode;
import com.tahabellaoui.creditservice.repositories.TelegramBindCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class TelegramBindCodeService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final TelegramBindCodeRepository repository;

    public TelegramBindCodeService(TelegramBindCodeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TelegramBindCodeResponse createForCustomer(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("customerId must be positive");
        }

        for (int attempt = 0; attempt < 20; attempt++) {
            String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
            if (!repository.existsByCode(code)) {
                LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(5);
                repository.save(new TelegramBindCode(code, customerId, expiresAt));
                return new TelegramBindCodeResponse(code, expiresAt);
            }
        }
        throw new IllegalStateException("Could not generate a unique Telegram binding code");
    }
}
