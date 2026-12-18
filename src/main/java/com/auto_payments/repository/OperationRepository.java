package com.auto_payments.repository;

import com.auto_payments.model.Operation;
import com.auto_payments.model.OperationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface OperationRepository extends JpaRepository<Operation, UUID>, JpaSpecificationExecutor<Operation> {

    @Transactional(readOnly = true)
    List<Operation> findByAutoPaymentId(UUID id);

    @Transactional(readOnly = true)
    Page<Operation> findByAutoPaymentId(Pageable pageable, UUID autoPaymentId);

    @Transactional(readOnly = true)
    Long countByAutoPaymentId(UUID autoPaymentId);

    @Transactional(readOnly = true)
    @Query("""
        SELECT COALESCE(SUM(o.amount), 0)
        FROM Operation o
        WHERE o.autoPaymentId = :autoPaymentId
          AND o.status = :status
        """)
    BigDecimal sumAmountByAutoPaymentIdAndStatus(@Param("autoPaymentId") UUID autoPaymentId, @Param("status") OperationStatus status);


}
