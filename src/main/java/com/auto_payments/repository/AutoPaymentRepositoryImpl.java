package com.auto_payments.repository;

import com.auto_payments.dto.rq.AutoPaymentFilter;
import com.auto_payments.model.AutoPayment;
import com.auto_payments.specification.AutoPaymentSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@RequiredArgsConstructor
public class AutoPaymentRepositoryImpl implements AutoPaymentRepositoryCustom {

    private final AutoPaymentRepository autoPaymentRepository;

    @Override
    public Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable) {
        Specification<AutoPayment> spec = Specification.where(null);

        Specification<AutoPayment> statusSpec = AutoPaymentSpecifications.hasStatus(filter.status());
        if (statusSpec != null) spec = spec.and(statusSpec);

        Specification<AutoPayment> periodSpec = AutoPaymentSpecifications.hasPeriod(filter.period());
        if (periodSpec != null) spec = spec.and(periodSpec);

        Specification<AutoPayment> amountSpec = AutoPaymentSpecifications.hasAmountBetween(filter.amountMin(), filter.amountMax());
        if (amountSpec != null) spec = spec.and(amountSpec);

        Specification<AutoPayment> nameSpec = AutoPaymentSpecifications.hasNameContaining(filter.nameContaining());
        if (nameSpec != null) spec = spec.and(nameSpec);

        Specification<AutoPayment> nextExecSpec = AutoPaymentSpecifications.hasNextExecutionBefore(null);
        if (nextExecSpec != null) spec = spec.and(nextExecSpec);

        return autoPaymentRepository.findAll(spec, pageable);
    }
}
