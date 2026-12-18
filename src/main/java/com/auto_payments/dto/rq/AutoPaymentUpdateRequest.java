package com.auto_payments.dto.rq;

import com.auto_payments.model.Period;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

public record AutoPaymentUpdateRequest(
        @Length(max = 255, message = "Name must be less than 255 characters") String name,
        @Length(max = 1000, message = "Description must be less than 1000 characters") String description,
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
        @Pattern(regexp = "(RUB|USD|EUR)", message = "Currency must be one of RUB, USD, EUR") String currency,
        @Pattern(regexp = "^(DAY|WEEK|MONTH|YEAR|CUSTOM)$", message = "Period must be one of DAY, WEEK, MONTH, YEAR") Period period,
        @Positive(message = "Custom interval seconds must be positive") Long customIntervalSeconds
) {

    public AutoPaymentUpdateRequest {
        if (period == Period.CUSTOM && customIntervalSeconds == null) {
            throw new IllegalArgumentException("Custom interval seconds must be provided for custom period");
        }
        if (period == Period.CUSTOM && customIntervalSeconds < 0) {
            throw new IllegalArgumentException("Custom interval seconds must be positive");
        }
    }
}
