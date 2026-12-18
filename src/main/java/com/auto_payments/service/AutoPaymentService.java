package com.auto_payments.service;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.dto.rq.AutoPaymentStatusUpdateRequest;
import com.auto_payments.dto.rq.AutoPaymentUpdateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.dto.rs.AutoPaymentUpdateStatusResponse;
import com.auto_payments.dto.rs.OperationResponse;
import com.auto_payments.exception.ConflictException;
import com.auto_payments.exception.InvalidStatusTransitionException;
import com.auto_payments.exception.ResourceNotFoundException;
import com.auto_payments.model.*;
import com.auto_payments.model.mapper.*;
import com.auto_payments.repository.AutoPaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AutoPaymentService {

    private final AutoPaymentRepository autoPaymentRepository;
    private final AutoPaymentCreateMapper autoPaymentCreateMapper;
    private final AutoPaymentUpdateMapper autoPaymentUpdateMapper;
    private final AutoPaymentUpdateStatusMapper autoPaymentUpdateStatusMapper;
    private final AutoPaymentResponseMapper autoPaymentResponseMapper;
    private final OperationMapper operationMapper;

    @Transactional
    public AutoPaymentResponse create(AutoPaymentCreateRequest request) {
        AutoPayment autoPayment = autoPaymentCreateMapper.toEntity(request);
        autoPayment.setNextExecutionAt(calculateNextPaymentDate(autoPayment.getPeriod(), autoPayment.getCustomIntervalSeconds()));
        AutoPayment savedAutoPayment = autoPaymentRepository.save(autoPayment);

        log.info("Autopayment created id={}, name={}, amount={}, nextPaymentDate={}",
                savedAutoPayment.getId(), savedAutoPayment.getName(), savedAutoPayment.getAmount(), savedAutoPayment.getNextExecutionAt());

        return autoPaymentCreateMapper.toDto(savedAutoPayment);
    }

    @Transactional
    public AutoPaymentResponse update(AutoPaymentUpdateRequest request, UUID id) {
        AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));
        AutoPayment updatedAutoPayment = autoPaymentRepository.save(autoPaymentUpdateMapper.toEntity(request, autoPayment));
        log.info("Autopayment updated id={}, name={}, amount={}, nextPaymentDate={}",
                updatedAutoPayment.getId(), updatedAutoPayment.getName(), updatedAutoPayment.getAmount(), updatedAutoPayment.getNextExecutionAt());

        return autoPaymentUpdateMapper.toDto(updatedAutoPayment);
    }

    @Transactional
    public AutoPaymentUpdateStatusResponse update(AutoPaymentStatusUpdateRequest request, UUID id) {
        AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));
        log.info("Autopayment old status={}, new status={}", autoPayment.getStatus(), request.status());
        autoPayment.transitionStatus(request.status());
        AutoPayment updatedStatusAutoPayment = autoPaymentRepository.save(autoPaymentUpdateStatusMapper.toEntity(request, autoPayment));
        log.info("Autopayment update status id={}, name={}, amount={}, status={}",
                updatedStatusAutoPayment.getId(), updatedStatusAutoPayment.getName(), updatedStatusAutoPayment.getAmount(), updatedStatusAutoPayment.getStatus());

        return autoPaymentUpdateStatusMapper.toDto(updatedStatusAutoPayment);
    }

    @Transactional
    public void delete(UUID id) {
        if (autoPaymentRepository.existsById(id)) {
            AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));

            if (AutoPaymentStatus.ACTIVE == autoPayment.getStatus()) {
                throw new ConflictException("Cannot remove an active auto payment");
            }
            autoPaymentRepository.delete(autoPayment);
            log.info("Autopayment deleted id={}", id);
        } else {
            throw new ResourceNotFoundException("AutoPayment not found");
        }
    }

    @Transactional
    public AutoPaymentResponse findById(UUID id) {
        return autoPaymentResponseMapper.toDto(autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found")));
    }

    @Transactional(readOnly = true)
    public Page<AutoPaymentResponse> findAll(Pageable pageable) {
        Page<AutoPayment> page = autoPaymentRepository.findAll(pageable);
        return page.map(autoPaymentResponseMapper::toDto);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OperationResponse executePayment(UUID id) {
        AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));
        if (autoPayment.getStatus() != AutoPaymentStatus.ACTIVE) {
            throw new InvalidStatusTransitionException("AutoPayment is not active");
        }
        LocalDateTime now = LocalDateTime.now();
        Operation operation = Operation.builder()
                .amount(autoPayment.getAmount())
                .currency(autoPayment.getCurrency())
                .status(OperationStatus.SUCCESS)
                .executedAt(now)
                .build();
        autoPayment.addOperation(operation);
        autoPayment.setNextExecutionAt(calculateNextPaymentDate(autoPayment.getPeriod(), autoPayment.getCustomIntervalSeconds()));
        autoPaymentRepository.flush();
        log.info("Autopayment executed operationId={}", operation.getId());
        return operationMapper.toDto(operation);
    }

    private LocalDateTime calculateNextPaymentDate(Period period, long customIntervalSeconds) {
        LocalDateTime now = LocalDateTime.now();
        return switch (period) {
            case DAY -> now.plusDays(1);
            case WEEK -> now.plusWeeks(1);
            case MONTH -> now.plusMonths(1);
            case YEAR -> now.plusYears(1);
            case CUSTOM -> now.plusSeconds(customIntervalSeconds);
        };
    }

}
