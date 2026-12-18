package com.auto_payments.dto.rs;

import com.auto_payments.model.AutoPaymentStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record AutoPaymentUpdateStatusResponse(
        UUID id,
        AutoPaymentStatus status,
        LocalDateTime updatedAt
) {
}
