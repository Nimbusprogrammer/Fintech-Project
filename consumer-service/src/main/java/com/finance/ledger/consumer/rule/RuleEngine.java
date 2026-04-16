package com.finance.ledger.consumer.rule;

import com.finance.ledger.shared.TransactionEvent;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RuleEngine {

    private final List<FraudRule> rules;

    public RuleEngine(List<FraudRule> rules) {
        this.rules = rules;
    }

    public Optional<String> evaluateRules(TransactionEvent event) {
        for (FraudRule rule : rules) {
            Optional<String> flagReason = rule.evaluate(event);
            if (flagReason.isPresent()) {
                return flagReason;
            }
        }
        return Optional.empty();
    }
}
