package com.finance.ledger.producer.controller;

import com.finance.ledger.producer.service.TransactionProducerService;
import com.finance.ledger.shared.TransactionEvent;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionProducerService transactionProducerService;

    public TransactionController(TransactionProducerService transactionProducerService) {
        this.transactionProducerService = transactionProducerService;
    }

    @PostMapping
    public ResponseEntity<String> ingestTransaction(@Valid @RequestBody TransactionEvent event) {
        transactionProducerService.publishTransaction(event);
        return ResponseEntity.accepted().body("Transaction accepted for processing");
    }
}
