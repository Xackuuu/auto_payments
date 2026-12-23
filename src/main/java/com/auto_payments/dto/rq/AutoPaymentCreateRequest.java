package com.auto_payments.dto.rq;

import com.auto_payments.model.Period;
import com.auto_payments.validation.ValidAutoPaymentPeriod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@ValidAutoPaymentPeriod
public record AutoPaymentCreateRequest(
        @NotBlank(message = "Name must not be blank") String name,
        String description,
        @NotNull(message = "Amount must not be null")@DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
        @NotNull(message = "Currency must not be null") @Pattern(regexp = "(RUB|USD|EUR)", message = "Currency must be one of RUB, USD, EUR") String currency,
        @NotNull(message = "Period must be one of DAY, WEEK, MONTH, YEAR, CUSTOM") Period period,
        @Positive(message = "Custom interval seconds must be positive") Long customIntervalSeconds
        ) {
}
