package com.auto_payments.event;

import com.auto_payments.model.Period;

import java.math.BigDecimal;

public record AutoPaymentDetails(
        String name,
        BigDecimal amount,
        Period period
) {}