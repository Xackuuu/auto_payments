package com.auto_payments.dto.rq;

import com.auto_payments.model.Period;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record AutoPaymentCreateRequest(
        @NotBlank(message = "Name must not be blank") String name,
        String description,
        @NotNull(message = "Amount must not be null")@DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
        @NotNull(message = "Currency must not be null") @Pattern(regexp = "(RUB|USD|EUR)", message = "Currency must be one of RUB, USD, EUR") String currency,
        @NotNull(message = "Period must be one of DAY, WEEK, MONTH, YEAR, CUSTOM") Period period,
        @Positive(message = "Custom interval seconds must be positive") Long customIntervalSeconds
        ) {

    public AutoPaymentCreateRequest {
        if (period == Period.CUSTOM && customIntervalSeconds == null) {
            throw new IllegalArgumentException("Custom interval seconds must be provided for custom period");
        }
        if (period == Period.CUSTOM && customIntervalSeconds < 0) {
            throw new IllegalArgumentException("Custom interval seconds must be positive");
        }
    }
}
