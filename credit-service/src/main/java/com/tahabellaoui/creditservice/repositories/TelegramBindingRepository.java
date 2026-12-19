package com.tahabellaoui.creditservice.repositories;

import com.tahabellaoui.creditservice.entities.TelegramBinding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramBindingRepository extends JpaRepository<TelegramBinding, Long> {

    Optional<TelegramBinding> findByTelegramChatId(String telegramChatId);
}
