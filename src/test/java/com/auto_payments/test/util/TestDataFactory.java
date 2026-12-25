package com.auto_payments.test.util;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.Period;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class TestDataFactory {

    public static AutoPaymentCreateRequest createValidAutoPaymentCreateRequest() {
        return new AutoPaymentCreateRequest(
                "Test Jpa",
                "Test Jpa for testing",
                new BigDecimal("100.00"),
                "USD",
                Period.CUSTOM,
                60L
        );
    }
    public static AutoPaymentResponse createValidAutoPaymentResponse() {
        return new AutoPaymentResponse(
                UUID.randomUUID(),
                "Test Controller",
                "Test Controller for testing",
                new BigDecimal("100.00"),
                "USD",
                Period.CUSTOM,
                60L,
                AutoPaymentStatus.ACTIVE,
                null,
                LocalDateTime.now().plusSeconds(60),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}
