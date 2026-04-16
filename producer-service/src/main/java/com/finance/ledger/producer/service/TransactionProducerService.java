package com.finance.ledger.producer.service;

import com.finance.ledger.shared.TransactionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class TransactionProducerService {

    private static final Logger log = LoggerFactory.getLogger(TransactionProducerService.class);
    private static final String TOPIC = "transactions.ingested";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public TransactionProducerService(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishTransaction(TransactionEvent event) {
        String key = event.userId(); // Partition by user ID to guarantee order per user
        
        // Ensure idempotency key exists, fallback to generate one if it bypassed constraints somehow
        TransactionEvent eventToPublish = event;
        if (event.idempotencyKey() == null) {
            eventToPublish = new TransactionEvent(UUID.randomUUID().toString(), event.userId(), event.amount(), event.currency(), event.timestamp());
        }

        log.info("Publishing transaction event: {}", eventToPublish.idempotencyKey());
        
        kafkaTemplate.send(TOPIC, key, eventToPublish)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish transaction {}", eventToPublish.idempotencyKey(), ex);
                    } else {
                        log.debug("Successfully published transaction {}", eventToPublish.idempotencyKey());
                    }
                });
    }
}
