package com.tahabellaoui.creditservice.services;

import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.entities.CreditStatus;
import com.tahabellaoui.creditservice.entities.TelegramBinding;
import com.tahabellaoui.creditservice.repositories.CreditApplicationRepository;
import com.tahabellaoui.creditservice.repositories.TelegramBindingRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements ApplicationRunner {

    private final CreditApplicationRepository applicationRepository;
    private final TelegramBindingRepository bindingRepository;
    private final CreditApplicationService creditApplicationService;

    public DataInitializer(CreditApplicationRepository applicationRepository,
                           TelegramBindingRepository bindingRepository,
                           CreditApplicationService creditApplicationService) {
        this.applicationRepository = applicationRepository;
        this.bindingRepository = bindingRepository;
        this.creditApplicationService = creditApplicationService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (applicationRepository.count() > 0) {
            return;
        }

        bindingRepository.save(new TelegramBinding(1L, "demo-chat-1", LocalDateTime.now()));
        bindingRepository.save(new TelegramBinding(2L, "demo-chat-2", LocalDateTime.now()));

        creditApplicationService.create(1L, new BigDecimal("12000.00"), 24, CreditChannel.ANGULAR);
        CreditApplication second = creditApplicationService.create(2L, new BigDecimal("25000.00"), 48,
                CreditChannel.ANGULAR);
        creditApplicationService.decide(second.getId(), CreditStatus.ACCEPTED, null, "demo-advisor");
    }
}
