package com.auto_payments.dto.rs;

import com.auto_payments.model.OperationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OperationResponse(
        UUID id,
        UUID autoPaymentId,
        BigDecimal amount,
        String currency,
        OperationStatus status,
        LocalDateTime executedAt,
        String errorMessage,
        LocalDateTime createdAt
) {
}
