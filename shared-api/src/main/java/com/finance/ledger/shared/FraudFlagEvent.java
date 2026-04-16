package com.finance.ledger.shared;

public record FraudFlagEvent(
    String transactionId,
    String idempotencyKey,
    String userId,
    String flaggedReason
) {}
