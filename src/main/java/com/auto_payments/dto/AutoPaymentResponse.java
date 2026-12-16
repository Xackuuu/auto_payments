package com.auto_payments.dto;


import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.Period;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AutoPaymentResponse(
        @NotNull UUID id,
        @NotBlank String name,
        String description,
        @NotNull BigDecimal amount,
        @NotBlank String currency,
        @NotNull Period period,
        @NotNull Long customIntervalSeconds,
        @NotNull AutoPaymentStatus status,
        LocalDateTime lastExecutionAt,
        @NotNull LocalDateTime nextExecutionAt,
        @NotNull LocalDateTime createdAt,
        @NotNull LocalDateTime updatedAt
        ) {
}
