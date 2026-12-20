package com.tahabellaoui.creditservice.services;

import com.tahabellaoui.creditservice.dto.CreditDashboard;
import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.entities.CreditStatus;
import com.tahabellaoui.creditservice.repositories.CreditApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CreditApplicationService {

    private final CreditApplicationRepository repository;

    public CreditApplicationService(CreditApplicationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CreditApplication create(Long customerId, BigDecimal amount, Integer durationMonths,
                                    CreditChannel channel) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("customerId must be positive");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (durationMonths == null || durationMonths <= 0) {
            throw new IllegalArgumentException("durationMonths must be positive");
        }
        if (channel == null) {
            throw new IllegalArgumentException("channel is required");
        }

        CreditApplication application = new CreditApplication();
        application.setReference(generateReference());
        application.setCustomerId(customerId);
        application.setAmount(amount);
        application.setDurationMonths(durationMonths);
        application.setStatus(CreditStatus.PENDING);
        application.setChannel(channel);
        application.setCreatedAt(LocalDateTime.now());
        return repository.save(application);
    }

    @Transactional(readOnly = true)
    public List<CreditApplication> findMy(Long customerId) {
        return repository.findAllByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public CreditApplication findById(Long id, Long customerId) {
        return repository.findByIdAndCustomerId(id, customerId)
                .orElseGet(() -> {
                    if (repository.existsById(id)) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                                "This credit application belongs to another customer");
                    }
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Credit application not found");
                });
    }

    @Transactional(readOnly = true)
    public List<CreditApplication> findAll() {
        return repository.findAll();
    }

    @Transactional
    public CreditApplication decide(Long id, CreditStatus decision, String rejectionReason,
                                    String decidedBy) {
        if (decision != CreditStatus.ACCEPTED && decision != CreditStatus.REJECTED) {
            throw new IllegalArgumentException("Decision must be ACCEPTED or REJECTED");
        }
        if (decidedBy == null || decidedBy.isBlank()) {
            throw new IllegalArgumentException("decidedBy is required");
        }
        if (decision == CreditStatus.REJECTED && (rejectionReason == null || rejectionReason.isBlank())) {
            throw new IllegalArgumentException("rejectionReason is required when rejecting an application");
        }

        CreditApplication application = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Credit application not found"));
        if (application.getStatus() != CreditStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Credit application has already been decided");
        }

        application.setStatus(decision);
        application.setRejectionReason(decision == CreditStatus.REJECTED ? rejectionReason.trim() : null);
        application.setDecidedBy(decidedBy.trim());
        application.setDecidedAt(LocalDateTime.now());
        return repository.save(application);
    }

    @Transactional(readOnly = true)
    public CreditDashboard dashboard(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' must be on or before 'to'");
        }

        List<CreditApplication> applications = repository.findAll().stream()
                .filter(application -> from == null
                        || !application.getCreatedAt().toLocalDate().isBefore(from))
                .filter(application -> to == null
                        || !application.getCreatedAt().toLocalDate().isAfter(to))
                .toList();
        long pending = applications.stream().filter(a -> a.getStatus() == CreditStatus.PENDING).count();
        long accepted = applications.stream().filter(a -> a.getStatus() == CreditStatus.ACCEPTED).count();
        long rejected = applications.stream().filter(a -> a.getStatus() == CreditStatus.REJECTED).count();

        List<CreditApplication> decided = applications.stream()
                .filter(a -> a.getDecidedAt() != null)
                .toList();
        double averageHours = decided.isEmpty() ? 0.0 : decided.stream()
                .mapToLong(a -> ChronoUnit.SECONDS.between(a.getCreatedAt(), a.getDecidedAt()))
                .average()
                .orElse(0.0) / 3600.0;

        return new CreditDashboard(pending, accepted, rejected, averageHours);
    }

    private String generateReference() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
            String reference = "CR-" + LocalDateTime.now().getYear() + "-" + suffix;
            if (!repository.existsByReference(reference)) {
                return reference;
            }
        }
        throw new IllegalStateException("Could not generate a unique credit application reference");
    }
}
