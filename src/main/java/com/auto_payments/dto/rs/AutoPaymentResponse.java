package com.auto_payments.dto.rs;


import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.Period;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AutoPaymentResponse(
        UUID id,
        String name,
        String description,
        BigDecimal amount,
        String currency,
        Period period,
        Long customIntervalSeconds,
        AutoPaymentStatus status,
        LocalDateTime lastExecutionAt,
        LocalDateTime nextExecutionAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
        ) {
}
