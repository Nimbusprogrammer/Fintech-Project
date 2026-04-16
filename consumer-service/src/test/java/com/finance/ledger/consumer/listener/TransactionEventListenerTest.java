package com.finance.ledger.consumer.listener;

import com.finance.ledger.consumer.entity.FraudFlagEntity;
import com.finance.ledger.consumer.entity.TransactionEntity;
import com.finance.ledger.consumer.repository.FraudFlagRepository;
import com.finance.ledger.consumer.repository.TransactionRepository;
import com.finance.ledger.consumer.rule.RuleEngine;
import com.finance.ledger.shared.TransactionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionEventListenerTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private FraudFlagRepository fraudFlagRepository;

    @Mock
    private RuleEngine ruleEngine;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private Acknowledgment acknowledgment;

    private TransactionEventListener transactionEventListener;

    @BeforeEach
    void setUp() {
        transactionEventListener = new TransactionEventListener(
                transactionRepository,
                fraudFlagRepository,
                ruleEngine,
                kafkaTemplate
        );
    }

    @Test
    void evaluatesRulesBeforePersistingAndPublishesFlaggedEvents() {
        TransactionEvent event = sampleEvent();

        when(ruleEngine.evaluateRules(event)).thenReturn(Optional.of("Velocity check failed"));
        when(transactionRepository.saveAndFlush(any(TransactionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        transactionEventListener.handleTransaction(event, acknowledgment);

        InOrder inOrder = inOrder(ruleEngine, transactionRepository);
        inOrder.verify(ruleEngine).evaluateRules(event);
        inOrder.verify(transactionRepository).saveAndFlush(any(TransactionEntity.class));

        ArgumentCaptor<TransactionEntity> transactionCaptor = ArgumentCaptor.forClass(TransactionEntity.class);
        verify(transactionRepository).saveAndFlush(transactionCaptor.capture());
        assertThat(transactionCaptor.getValue().getStatus()).isEqualTo("FLAGGED");

        ArgumentCaptor<FraudFlagEntity> fraudFlagCaptor = ArgumentCaptor.forClass(FraudFlagEntity.class);
        verify(fraudFlagRepository).save(fraudFlagCaptor.capture());
        assertThat(fraudFlagCaptor.getValue().getReason()).isEqualTo("Velocity check failed");

        verify(kafkaTemplate).send(anyString(), anyString(), any());
        verify(acknowledgment).acknowledge();
    }

    @Test
    void acknowledgesDuplicatesWithoutPublishingFlags() {
        TransactionEvent event = sampleEvent();

        when(ruleEngine.evaluateRules(event)).thenReturn(Optional.empty());
        when(transactionRepository.saveAndFlush(any(TransactionEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        transactionEventListener.handleTransaction(event, acknowledgment);

        verify(acknowledgment).acknowledge();
        verify(fraudFlagRepository, never()).save(any(FraudFlagEntity.class));
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }

    private TransactionEvent sampleEvent() {
        return new TransactionEvent(
                "idem-listener",
                "user-listener",
                BigDecimal.valueOf(800),
                "INR",
                Instant.parse("2026-04-17T12:30:00Z")
        );
    }
}
