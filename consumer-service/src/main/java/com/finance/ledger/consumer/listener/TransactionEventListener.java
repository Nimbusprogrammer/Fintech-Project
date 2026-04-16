package com.finance.ledger.consumer.listener;

import com.finance.ledger.consumer.entity.FraudFlagEntity;
import com.finance.ledger.consumer.entity.TransactionEntity;
import com.finance.ledger.consumer.repository.FraudFlagRepository;
import com.finance.ledger.consumer.repository.TransactionRepository;
import com.finance.ledger.consumer.rule.RuleEngine;
import com.finance.ledger.shared.FraudFlagEvent;
import com.finance.ledger.shared.TransactionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class TransactionEventListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventListener.class);
    private static final String FLAGGED_TOPIC = "transactions.flagged";

    private final TransactionRepository transactionRepository;
    private final FraudFlagRepository fraudFlagRepository;
    private final RuleEngine ruleEngine;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public TransactionEventListener(TransactionRepository transactionRepository,
                                    FraudFlagRepository fraudFlagRepository,
                                    RuleEngine ruleEngine,
                                    KafkaTemplate<String, Object> kafkaTemplate) {
        this.transactionRepository = transactionRepository;
        this.fraudFlagRepository = fraudFlagRepository;
        this.ruleEngine = ruleEngine;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "transactions.ingested", groupId = "ledger-consumer-group")
    @Transactional
    public void handleTransaction(TransactionEvent event, Acknowledgment ack) {
        log.info("Received transaction for user: {}, idempotencyKey: {}", event.userId(), event.idempotencyKey());

        Optional<String> flagReason = ruleEngine.evaluateRules(event);

        String status = flagReason.isPresent() ? "FLAGGED" : "APPROVED";
        TransactionEntity entity = new TransactionEntity(
            UUID.randomUUID().toString(),
            event.idempotencyKey(),
            event.userId(),
            event.amount(),
            event.currency(),
            event.timestamp(),
            status
        );

        try {
            transactionRepository.saveAndFlush(entity);

            if (flagReason.isPresent()) {
                log.warn("Transaction FLAGGED for user {}: {}", event.userId(), flagReason.get());
                FraudFlagEntity flagEntity = new FraudFlagEntity(entity.getId(), event.userId(), flagReason.get());
                fraudFlagRepository.save(flagEntity);

                FraudFlagEvent fraudEvent = new FraudFlagEvent(entity.getId(), event.idempotencyKey(), event.userId(), flagReason.get());
                kafkaTemplate.send(FLAGGED_TOPIC, event.userId(), fraudEvent);
            }

            // Always manually ack after successful completion
            ack.acknowledge();
            log.info("Successfully processed and acknowledged transaction {}", event.idempotencyKey());

        } catch (DataIntegrityViolationException ex) {
            log.warn("Duplicate consumer event detected for idempotencyKey: {}. Discarding smoothly.", event.idempotencyKey());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed to process transaction {}", event.idempotencyKey(), ex);
            throw ex;
        }
    }
}
