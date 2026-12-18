package com.auto_payments.repository;

import com.auto_payments.dto.rq.AutoPaymentFilter;
import com.auto_payments.model.AutoPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AutoPaymentRepositoryCustom {

    Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable);
}
