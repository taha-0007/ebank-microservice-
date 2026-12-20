package com.tahabellaoui.analyticsservice.models;

import com.tahabellaoui.analyticsservice.events.OperationEvent;
import com.tahabellaoui.analyticsservice.events.OperationType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AccountStats {

    private String accountId;
    private long operationCount;
    private BigDecimal totalDebit = BigDecimal.ZERO;
    private BigDecimal totalCredit = BigDecimal.ZERO;
    private LocalDateTime lastUpdated;

    public AccountStats() {
    }

    public AccountStats add(String key, OperationEvent event) {
        accountId = key;
        operationCount++;
        if (event.type() == OperationType.DEBIT) {
            totalDebit = totalDebit.add(event.amount());
        } else if (event.type() == OperationType.CREDIT) {
            totalCredit = totalCredit.add(event.amount());
        }
        lastUpdated = event.timestamp();
        return this;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public long getOperationCount() {
        return operationCount;
    }

    public void setOperationCount(long operationCount) {
        this.operationCount = operationCount;
    }

    public BigDecimal getTotalDebit() {
        return totalDebit;
    }

    public void setTotalDebit(BigDecimal totalDebit) {
        this.totalDebit = totalDebit;
    }

    public BigDecimal getTotalCredit() {
        return totalCredit;
    }

    public void setTotalCredit(BigDecimal totalCredit) {
        this.totalCredit = totalCredit;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
