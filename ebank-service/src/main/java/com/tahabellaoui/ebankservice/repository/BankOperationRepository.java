package com.tahabellaoui.ebankservice.repository;

import com.tahabellaoui.ebankservice.entities.BankOperation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankOperationRepository extends JpaRepository<BankOperation, Long> {
}
