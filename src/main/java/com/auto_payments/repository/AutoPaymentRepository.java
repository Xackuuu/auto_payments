package com.auto_payments.repository;

import com.auto_payments.model.AutoPayment;
import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.Period;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AutoPaymentRepository extends JpaRepository<AutoPayment, UUID>, JpaSpecificationExecutor<AutoPayment>, AutoPaymentRepositoryCustom {

    @Override
    <S extends AutoPayment> S save(S entity);

    @Override
    @Transactional(readOnly = true)
    Optional<AutoPayment> findById(UUID uuid);

    @Override
    @Transactional(readOnly = true)
    Page<AutoPayment> findAll(Pageable pageable);

    @Override
    void deleteById(UUID uuid);

    @Override
    @Transactional(readOnly = true)
    long count();

    @Override
    @Transactional(readOnly = true)
    boolean existsById(UUID uuid);

    @Transactional(readOnly = true)
    List<AutoPayment> findByStatus(AutoPaymentStatus status);

    @Transactional(readOnly = true)
    List<AutoPayment> findByStatusAndPeriod(AutoPaymentStatus status, Period period);

    @Transactional(readOnly = true)
    List<AutoPayment> findByNextExecutionAtBefore(LocalDateTime nextExecutionAt);

    @Transactional(readOnly = true)
    List<AutoPayment> findByStatusInAndPeriodIn(List<AutoPaymentStatus> statuses, List<Period> periods);

    @Query("""
            select count(ap) from AutoPayment ap
            where ap.status = 'ACTIVE'
            """)
    @Transactional(readOnly = true)
    long countActive();

    @Query("""
            select ap from AutoPayment ap
            where ap.status = :status
            and (:period is null or ap.period = :period)
            """)
    @Transactional(readOnly = true)
    Page<AutoPayment> findFiltered(@Param("status") AutoPaymentStatus status,
                                   @Param("period") Period period,
                                   @Param("sortField") String sortField,
                                   @Param("sortDirection") String sortDirection,
                                   Pageable pageable);
}
