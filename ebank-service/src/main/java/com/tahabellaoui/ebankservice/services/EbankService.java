package com.tahabellaoui.ebankservice.services;

import com.tahabellaoui.ebankservice.entities.BankAccount;
import com.tahabellaoui.ebankservice.entities.BankOperation;
import com.tahabellaoui.ebankservice.entities.OperationType;
import com.tahabellaoui.ebankservice.events.OperationEvent;
import com.tahabellaoui.ebankservice.feign.CustomerRestClient;
import com.tahabellaoui.ebankservice.model.Customer;
import com.tahabellaoui.ebankservice.repository.BankAccountRepository;
import com.tahabellaoui.ebankservice.repository.BankOperationRepository;
import org.springframework.ai.mcp.annotation.McpTool;       // <-- IMPORT AJOUTÉ
import org.springframework.ai.mcp.annotation.McpToolParam;    // <-- IMPORT AJOUTÉ
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class EbankService {

    private final BankAccountRepository accountRepository;
    private final BankOperationRepository operationRepository;
    private final CustomerRestClient customerRestClient;
    private final KafkaTemplate<String, OperationEvent> kafkaTemplate;

    public EbankService(BankAccountRepository accountRepository,
                        BankOperationRepository operationRepository,
                        CustomerRestClient customerRestClient,
                        KafkaTemplate<String, OperationEvent> kafkaTemplate) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.customerRestClient = customerRestClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    @McpTool(description = "Get all Bank accounts")
    public List<BankAccount> getAllBankAccounts() {
        List<BankAccount> bankAccounts = accountRepository.findAll();

        bankAccounts.forEach(bankAccount -> {
            try {
                bankAccount.setCustomer(
                        customerRestClient.getCustomerById(bankAccount.getCustomerId())
                );
            } catch (Exception e) {
                // Fallback si le customer-service est éteint
                bankAccount.setCustomer(new Customer(bankAccount.getCustomerId(), "Not available", "Not available"));
            }
        });

        return bankAccounts;
    }

    @McpTool(description = "Get a bank account by id")
    public BankAccount getBankAccountById(String id) {
        BankAccount bankAccount = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        bankAccount.setCustomer(
                customerRestClient.getCustomerById(bankAccount.getCustomerId())
        );

        return bankAccount;
    }

    @McpTool(description = "Save a new bank Account")
    public BankAccount save(
            @McpToolParam(description = "The bank account to save (balance, type, customerId)") BankAccount bankAccount) {
        try {
            Customer customer = customerRestClient.getCustomerById(bankAccount.getCustomerId());

            bankAccount.setId(UUID.randomUUID().toString());
            bankAccount.setCreatedAt(new Date());

            return accountRepository.save(bankAccount);

        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    @Transactional
    public BankOperation recordOperation(String accountId, OperationType type, BigDecimal amount) {
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Operation type is required");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Amount must have at most two decimal places", exception);
        }

        BankAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        BigDecimal updatedBalance = BigDecimal.valueOf(account.getBalance());
        updatedBalance = type == OperationType.DEBIT
                ? updatedBalance.subtract(amount)
                : updatedBalance.add(amount);
        if (updatedBalance.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient account balance");
        }

        account.setBalance(updatedBalance.doubleValue());
        accountRepository.save(account);

        BankOperation operation = new BankOperation();
        operation.setAccountId(accountId);
        operation.setType(type);
        operation.setAmount(amount);
        operation.setTimestamp(java.time.LocalDateTime.now());
        BankOperation savedOperation = operationRepository.save(operation);

        OperationEvent event = new OperationEvent(savedOperation.getId(), accountId, type,
                savedOperation.getAmount(),
                savedOperation.getTimestamp());
        try {
            kafkaTemplate.send("bank-operations", accountId, event).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing bank operation event", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Could not publish bank operation event", exception);
        }
        return savedOperation;
    }
}