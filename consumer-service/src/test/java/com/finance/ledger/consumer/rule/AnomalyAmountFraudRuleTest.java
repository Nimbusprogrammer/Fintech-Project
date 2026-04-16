package com.finance.ledger.consumer.rule;

import com.finance.ledger.consumer.entity.TransactionEntity;
import com.finance.ledger.consumer.repository.TransactionRepository;
import com.finance.ledger.shared.TransactionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnomalyAmountFraudRuleTest {

    @Mock
    private TransactionRepository transactionRepository;

    private AnomalyAmountFraudRule anomalyAmountFraudRule;

    @BeforeEach
    void setUp() {
        anomalyAmountFraudRule = new AnomalyAmountFraudRule(transactionRepository);
    }

    @Test
    void flagsWhenAmountExceedsRollingMeanPlusThreeSigma() {
        TransactionEvent event = new TransactionEvent(
                "idem-3",
                "user-456",
                BigDecimal.valueOf(200),
                "INR",
                Instant.parse("2026-04-17T11:00:00Z")
        );

        when(transactionRepository.findTop20ByUserIdAndStatusOrderByCreatedAtDesc(event.userId(), "APPROVED"))
                .thenReturn(List.of(
                        approvedTransaction("90.00", 1),
                        approvedTransaction("95.00", 2),
                        approvedTransaction("98.00", 3),
                        approvedTransaction("99.00", 4),
                        approvedTransaction("100.00", 5),
                        approvedTransaction("101.00", 6),
                        approvedTransaction("102.00", 7),
                        approvedTransaction("103.00", 8),
                        approvedTransaction("105.00", 9),
                        approvedTransaction("110.00", 10)
                ));

        assertThat(anomalyAmountFraudRule.evaluate(event))
                .hasValueSatisfying(reason -> assertThat(reason).contains("Amount anomaly check failed"));
    }

    @Test
    void skipsAnomalyCheckWhenHistoryIsTooSmall() {
        TransactionEvent event = new TransactionEvent(
                "idem-4",
                "user-456",
                BigDecimal.valueOf(200),
                "INR",
                Instant.parse("2026-04-17T11:05:00Z")
        );

        when(transactionRepository.findTop20ByUserIdAndStatusOrderByCreatedAtDesc(event.userId(), "APPROVED"))
                .thenReturn(List.of(
                        approvedTransaction("100.00", 1),
                        approvedTransaction("102.00", 2),
                        approvedTransaction("104.00", 3)
                ));

        assertThat(anomalyAmountFraudRule.evaluate(event)).isEmpty();
    }

    @Test
    void skipsAnomalyCheckWhenHistoryHasNoVariance() {
        TransactionEvent event = new TransactionEvent(
                "idem-5",
                "user-456",
                BigDecimal.valueOf(200),
                "INR",
                Instant.parse("2026-04-17T11:10:00Z")
        );

        when(transactionRepository.findTop20ByUserIdAndStatusOrderByCreatedAtDesc(event.userId(), "APPROVED"))
                .thenReturn(List.of(
                        approvedTransaction("100.00", 1),
                        approvedTransaction("100.00", 2),
                        approvedTransaction("100.00", 3),
                        approvedTransaction("100.00", 4),
                        approvedTransaction("100.00", 5),
                        approvedTransaction("100.00", 6),
                        approvedTransaction("100.00", 7),
                        approvedTransaction("100.00", 8),
                        approvedTransaction("100.00", 9),
                        approvedTransaction("100.00", 10)
                ));

        assertThat(anomalyAmountFraudRule.evaluate(event)).isEmpty();
    }

    private TransactionEntity approvedTransaction(String amount, int secondsAgo) {
        return new TransactionEntity(
                "txn-" + secondsAgo,
                "idem-" + secondsAgo,
                "user-456",
                new BigDecimal(amount),
                "INR",
                Instant.parse("2026-04-17T11:00:00Z").minusSeconds(secondsAgo),
                "APPROVED"
        );
    }
}
