package com.tahabellaoui.ebankservice;

import com.tahabellaoui.ebankservice.entities.BankAccount;
import com.tahabellaoui.ebankservice.entities.BankOperation;
import com.tahabellaoui.ebankservice.entities.OperationType;
import com.tahabellaoui.ebankservice.events.OperationEvent;
import com.tahabellaoui.ebankservice.feign.CustomerRestClient;
import com.tahabellaoui.ebankservice.repository.BankAccountRepository;
import com.tahabellaoui.ebankservice.repository.BankOperationRepository;
import com.tahabellaoui.ebankservice.services.EbankService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EbankOperationServiceTest {

    @Mock
    private BankAccountRepository accountRepository;

    @Mock
    private BankOperationRepository operationRepository;

    @Mock
    private CustomerRestClient customerRestClient;

    @Mock
    private KafkaTemplate<String, OperationEvent> kafkaTemplate;

    private EbankService ebankService;

    @BeforeEach
    void setUp() {
        ebankService = new EbankService(accountRepository, operationRepository, customerRestClient, kafkaTemplate);
    }

    @Test
    void recordsDebitUpdatesBalanceAndPublishesAccountKeyedEvent() {
        BankAccount account = BankAccount.builder()
                .id("account-1")
                .balance(100.00)
                .build();
        when(accountRepository.findById("account-1")).thenReturn(Optional.of(account));
        when(operationRepository.save(any(BankOperation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(kafkaTemplate.send(eq("bank-operations"), eq("account-1"), any(OperationEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        ebankService.recordOperation("account-1", OperationType.DEBIT, new BigDecimal("25.50"));

        assertEquals(74.5, account.getBalance());
        ArgumentCaptor<OperationEvent> eventCaptor = ArgumentCaptor.forClass(OperationEvent.class);
        verify(kafkaTemplate).send(eq("bank-operations"), eq("account-1"), eventCaptor.capture());
        assertEquals("account-1", eventCaptor.getValue().accountId());
        assertEquals(OperationType.DEBIT, eventCaptor.getValue().type());
        assertEquals(new BigDecimal("25.50"), eventCaptor.getValue().amount());
    }
}
