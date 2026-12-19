package com.tahabellaoui.creditservice.repositories;

import com.tahabellaoui.creditservice.entities.CreditApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditApplicationRepository extends JpaRepository<CreditApplication, Long> {

    boolean existsByReference(String reference);

    List<CreditApplication> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<CreditApplication> findByIdAndCustomerId(Long id, Long customerId);
}
