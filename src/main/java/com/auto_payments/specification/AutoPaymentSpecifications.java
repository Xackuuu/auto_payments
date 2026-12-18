package com.auto_payments.specification;

import com.auto_payments.model.AutoPayment;
import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.Period;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AutoPaymentSpecifications {

    public static Specification<AutoPayment> hasStatus(AutoPaymentStatus status) {
        if (status == null) return null;
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<AutoPayment> hasPeriod(Period period) {
        if (period == null) return null;
        return (root, query, cb) -> cb.equal(root.get("period"), period);
    }

    public static Specification<AutoPayment> hasAmountBetween(BigDecimal min, BigDecimal max) {
        return (root, query, cb) -> {
            if (min == null && max == null) return null;
            if (min != null && max != null) return cb.between(root.get("amount"), min, max);
            if (min != null) return cb.greaterThanOrEqualTo(root.get("amount"), min);
            return cb.lessThanOrEqualTo(root.get("amount"), max);
        };
    }

    public static Specification<AutoPayment> hasNextExecutionBefore(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        return (root, query, cb) -> cb.lessThan(root.get("nextExecutionAt"), dateTime);
    }

    public static Specification<AutoPayment> hasNameContaining(String name) {
        if (name == null) return null;
        return (root, query, cb) -> cb.like(root.get("name"), "%" + name + "%");
    }
}
