package com.finance.ledger.consumer.rule;

import com.finance.ledger.shared.TransactionEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RuleEngineTest {

    @Mock
    private FraudRule firstRule;

    @Mock
    private FraudRule secondRule;

    @Test
    void returnsTheFirstMatchingRuleReason() {
        TransactionEvent event = sampleEvent();
        RuleEngine ruleEngine = new RuleEngine(List.of(firstRule, secondRule));

        when(firstRule.evaluate(event)).thenReturn(Optional.of("Velocity check failed"));

        assertThat(ruleEngine.evaluateRules(event)).contains("Velocity check failed");
        verify(secondRule, never()).evaluate(any());
    }

    @Test
    void continuesUntilARuleMatches() {
        TransactionEvent event = sampleEvent();
        RuleEngine ruleEngine = new RuleEngine(List.of(firstRule, secondRule));

        when(firstRule.evaluate(event)).thenReturn(Optional.empty());
        when(secondRule.evaluate(event)).thenReturn(Optional.of("Amount anomaly check failed"));

        assertThat(ruleEngine.evaluateRules(event)).contains("Amount anomaly check failed");
        verify(secondRule).evaluate(event);
    }

    private TransactionEvent sampleEvent() {
        return new TransactionEvent(
                "idem-rule",
                "user-rule",
                BigDecimal.valueOf(150),
                "INR",
                Instant.parse("2026-04-17T12:00:00Z")
        );
    }
}
