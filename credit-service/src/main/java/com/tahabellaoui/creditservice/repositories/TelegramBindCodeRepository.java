package com.tahabellaoui.creditservice.repositories;

import com.tahabellaoui.creditservice.entities.TelegramBindCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TelegramBindCodeRepository extends JpaRepository<TelegramBindCode, Long> {

    boolean existsByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select bindCode from TelegramBindCode bindCode where bindCode.code = :code")
    Optional<TelegramBindCode> findByCodeForUpdate(@Param("code") String code);
}
