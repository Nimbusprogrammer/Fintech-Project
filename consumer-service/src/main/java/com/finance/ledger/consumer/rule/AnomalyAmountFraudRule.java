package com.finance.ledger.consumer.rule;

import com.finance.ledger.consumer.entity.TransactionEntity;
import com.finance.ledger.consumer.repository.TransactionRepository;
import com.finance.ledger.shared.TransactionEvent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Component
public class AnomalyAmountFraudRule implements FraudRule {

    private static final int MINIMUM_HISTORY = 10;
    private static final String APPROVED_STATUS = "APPROVED";

    private final TransactionRepository transactionRepository;

    public AnomalyAmountFraudRule(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Override
    public Optional<String> evaluate(TransactionEvent event) {
        List<TransactionEntity> history =
                transactionRepository.findTop20ByUserIdAndStatusOrderByCreatedAtDesc(event.userId(), APPROVED_STATUS);

        if (history.size() < MINIMUM_HISTORY) {
            return Optional.empty();
        }

        double mean = history.stream()
                .map(TransactionEntity::getAmount)
                .mapToDouble(BigDecimal::doubleValue)
                .average()
                .orElse(0.0d);

        double variance = history.stream()
                .map(TransactionEntity::getAmount)
                .mapToDouble(amount -> {
                    double delta = amount.doubleValue() - mean;
                    return delta * delta;
                })
                .average()
                .orElse(0.0d);

        double standardDeviation = Math.sqrt(variance);
        if (standardDeviation == 0.0d) {
            return Optional.empty();
        }

        BigDecimal threshold = BigDecimal.valueOf(mean + (3 * standardDeviation))
                .setScale(2, RoundingMode.HALF_UP);

        if (event.amount().compareTo(threshold) > 0) {
            return Optional.of("Amount anomaly check failed: amount " + event.amount()
                    + " exceeded rolling threshold " + threshold);
        }

        return Optional.empty();
    }
}
