package com.finance.ledger.consumer.rule;

import com.finance.ledger.consumer.repository.TransactionRepository;
import com.finance.ledger.shared.TransactionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VelocityFraudRuleTest {

    @Mock
    private TransactionRepository transactionRepository;

    private VelocityFraudRule velocityFraudRule;

    @BeforeEach
    void setUp() {
        velocityFraudRule = new VelocityFraudRule(transactionRepository);
    }

    @Test
    void flagsWhenUserAlreadyHasFiveTransactionsInTrailingMinute() {
        TransactionEvent event = new TransactionEvent(
                "idem-1",
                "user-123",
                BigDecimal.valueOf(900),
                "INR",
                Instant.parse("2026-04-17T10:00:00Z")
        );

        when(transactionRepository.countByUserIdAndCreatedAtBetween(
                event.userId(),
                event.timestamp().minusSeconds(60),
                event.timestamp()
        )).thenReturn(5);

        assertThat(velocityFraudRule.evaluate(event))
                .contains("Velocity check failed: >5 transactions in 1 minute");
    }

    @Test
    void doesNotFlagWhenUserIsBelowVelocityThreshold() {
        TransactionEvent event = new TransactionEvent(
                "idem-2",
                "user-123",
                BigDecimal.valueOf(450),
                "INR",
                Instant.parse("2026-04-17T10:01:00Z")
        );

        when(transactionRepository.countByUserIdAndCreatedAtBetween(
                event.userId(),
                event.timestamp().minusSeconds(60),
                event.timestamp()
        )).thenReturn(4);

        assertThat(velocityFraudRule.evaluate(event)).isEmpty();
    }
}
