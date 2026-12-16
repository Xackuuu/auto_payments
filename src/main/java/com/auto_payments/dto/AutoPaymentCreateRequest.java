package com.auto_payments.dto;

import com.auto_payments.model.Period;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record AutoPaymentCreateRequest(
        @NotBlank(message = "Name must not be blank") String name,
        String description,
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
        @Pattern(regexp = "(RUB|USD|EUR)", message = "Currency must be one of RUB, USD, EUR") String currency,
        @NotBlank(message = "Period must not be blank")
        @Pattern(regexp = "^(DAY|WEEK|MONTH|YEAR|CUSTOM)$", message = "Period must be one of WEEK, MONTH, YEAR") Period period,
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
