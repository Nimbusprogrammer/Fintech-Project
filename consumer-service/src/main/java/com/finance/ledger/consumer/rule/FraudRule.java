package com.finance.ledger.consumer.rule;

import com.finance.ledger.shared.TransactionEvent;
import java.util.Optional;

public interface FraudRule {
    /**
     * Evaluates a transaction event against fraud rules.
     * @param event The incoming transaction.
     * @return Optional containing the fraud reason if flagged, empty if clean.
     */
    Optional<String> evaluate(TransactionEvent event);
}
