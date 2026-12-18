package com.auto_payments.dto.rq;

import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.Period;

import java.math.BigDecimal;

public record AutoPaymentFilter(
        AutoPaymentStatus status,
        Period period,
        BigDecimal amountMin,
        BigDecimal amountMax,
        String nameContaining
) {
}
