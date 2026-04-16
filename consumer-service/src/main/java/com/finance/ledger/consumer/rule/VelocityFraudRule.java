package com.finance.ledger.consumer.rule;

import com.finance.ledger.consumer.repository.TransactionRepository;
import com.finance.ledger.shared.TransactionEvent;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Component
public class VelocityFraudRule implements FraudRule {

    private static final int MAX_TRANSACTIONS_PER_MINUTE = 5;
    private final TransactionRepository transactionRepository;

    public VelocityFraudRule(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Override
    public Optional<String> evaluate(TransactionEvent event) {
        Instant oneMinuteAgo = event.timestamp().minus(1, ChronoUnit.MINUTES);
        int recentTransactions = transactionRepository.countByUserIdAndCreatedAtBetween(
                event.userId(),
                oneMinuteAgo,
                event.timestamp()
        );

        if (recentTransactions >= MAX_TRANSACTIONS_PER_MINUTE) {
            return Optional.of("Velocity check failed: >" + MAX_TRANSACTIONS_PER_MINUTE + " transactions in 1 minute");
        }

        return Optional.empty();
    }
}
