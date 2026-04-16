package com.finance.ledger.shared;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public record TransactionEvent(
    @NotBlank(message = "Idempotency Key is required") String idempotencyKey,
    @NotBlank(message = "User ID is required") String userId,
    @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
    @NotBlank(message = "Currency is required") String currency,
    Instant timestamp
) {
    public TransactionEvent {
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }
}
