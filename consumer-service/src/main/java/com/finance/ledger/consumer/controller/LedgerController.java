package com.finance.ledger.consumer.controller;

import com.finance.ledger.consumer.entity.FraudFlagEntity;
import com.finance.ledger.consumer.entity.TransactionEntity;
import com.finance.ledger.consumer.repository.FraudFlagRepository;
import com.finance.ledger.consumer.repository.TransactionRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
public class LedgerController {

    private final TransactionRepository transactionRepository;
    private final FraudFlagRepository fraudFlagRepository;

    public LedgerController(TransactionRepository transactionRepository, FraudFlagRepository fraudFlagRepository) {
        this.transactionRepository = transactionRepository;
        this.fraudFlagRepository = fraudFlagRepository;
    }

    @GetMapping("/transactions")
    public ResponseEntity<Page<TransactionEntity>> getTransactions(
            @RequestParam String userId,
            @RequestParam(required = false) Boolean flagged,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Specification<TransactionEntity> specification = byUserId(userId);

        if (flagged != null) {
            specification = specification.and(byStatus(flagged ? "FLAGGED" : "APPROVED"));
        }

        if (from != null) {
            specification = specification.and(createdAtOnOrAfter(from));
        }

        if (to != null) {
            specification = specification.and(createdAtOnOrBefore(to));
        }

        Page<TransactionEntity> transactions = transactionRepository.findAll(specification, pageRequest);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/users/{userId}/flagged")
    public ResponseEntity<Page<FraudFlagEntity>> getUserFraudFlags(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(fraudFlagRepository.findByUserId(userId, pageRequest));
    }

    private Specification<TransactionEntity> byUserId(String userId) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("userId"), userId);
    }

    private Specification<TransactionEntity> byStatus(String status) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("status"), status);
    }

    private Specification<TransactionEntity> createdAtOnOrAfter(Instant from) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), from);
    }

    private Specification<TransactionEntity> createdAtOnOrBefore(Instant to) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), to);
    }
}
