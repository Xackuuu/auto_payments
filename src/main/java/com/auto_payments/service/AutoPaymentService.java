package com.auto_payments.service;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.dto.rq.AutoPaymentFilter;
import com.auto_payments.dto.rq.AutoPaymentStatusUpdateRequest;
import com.auto_payments.dto.rq.AutoPaymentUpdateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.dto.rs.AutoPaymentUpdateStatusResponse;
import com.auto_payments.dto.rs.OperationResponse;
import com.auto_payments.event.*;
import com.auto_payments.exception.ConflictException;
import com.auto_payments.exception.InvalidStatusTransitionException;
import com.auto_payments.exception.ResourceNotFoundException;
import com.auto_payments.model.*;
import com.auto_payments.model.mapper.*;
import com.auto_payments.repository.AutoPaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AutoPaymentService {

    private final AutoPaymentRepository autoPaymentRepository;
    private final AutoPaymentCreateMapper autoPaymentCreateMapper;
    private final AutoPaymentUpdateMapper autoPaymentUpdateMapper;
    private final AutoPaymentUpdateStatusMapper autoPaymentUpdateStatusMapper;
    private final AutoPaymentResponseMapper autoPaymentResponseMapper;
    private final OperationMapper operationMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public AutoPaymentResponse create(AutoPaymentCreateRequest request) {
        AutoPayment autoPayment = autoPaymentCreateMapper.toEntity(request);
        autoPayment.setNextExecutionAt(calculateNextPaymentDate(autoPayment.getPeriod(), autoPayment.getCustomIntervalSeconds()));
        AutoPayment savedAutoPayment = autoPaymentRepository.save(autoPayment);

        eventPublisher.publishEvent(
                new AutoPaymentCreatedEvent(
                        "AUTO_PAYMENT_CREATED",
                        savedAutoPayment.getId(),
                        savedAutoPayment.getCreatedAt(),
                        new AutoPaymentDetails(
                                savedAutoPayment.getName(),
                                savedAutoPayment.getAmount(),
                                savedAutoPayment.getPeriod()
                        )
                )
        );
        return autoPaymentCreateMapper.toDto(savedAutoPayment);
    }

    @Transactional
    public AutoPaymentResponse update(AutoPaymentUpdateRequest request, UUID id) {
        AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));

        if (request.period() != null && autoPayment.getPeriod() != request.period()) {
            autoPayment.setNextExecutionAt(calculateNextPaymentDate(request.period(), request.customIntervalSeconds()));
        }
        if (request.period() != null && AutoPaymentStatus.COMPLETED == autoPayment.getStatus()) {
            throw new ConflictException("Cannot update period of a completed auto payment");
        }
        if (request.period() == Period.CUSTOM && request.customIntervalSeconds() == null || request.customIntervalSeconds() <= 0) {
            throw  new IllegalArgumentException("customIntervalSeconds must be greater than 0 for CUSTOM period");
        }
        AutoPayment updatedAutoPayment = autoPaymentRepository.save(autoPaymentUpdateMapper.toEntity(request, autoPayment));
        return autoPaymentUpdateMapper.toDto(updatedAutoPayment);
    }

    @Transactional
    public AutoPaymentUpdateStatusResponse update(AutoPaymentStatusUpdateRequest request, UUID id) {
        AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));
        autoPayment.transitionStatus(request.status());
        AutoPayment updatedStatusAutoPayment = autoPaymentRepository.save(autoPaymentUpdateStatusMapper.toEntity(request, autoPayment));

        eventPublisher.publishEvent(
                new AutoPaymentStatusChangedEvent(
                        "AUTO_PAYMENT_STATUS_CHANGED",
                        updatedStatusAutoPayment.getId(),
                        updatedStatusAutoPayment.getCreatedAt(),
                        new AutoPaymentDetails(
                                updatedStatusAutoPayment.getName(),
                                updatedStatusAutoPayment.getAmount(),
                                updatedStatusAutoPayment.getPeriod()
                        )
                )
        );
        return autoPaymentUpdateStatusMapper.toDto(updatedStatusAutoPayment);
    }

    @Transactional
    public void delete(UUID id) {
        AutoPayment autoPayment = autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found"));

        if (AutoPaymentStatus.ACTIVE == autoPayment.getStatus()) {
            throw new ConflictException("Cannot remove an active auto payment");
        }
        autoPaymentRepository.delete(autoPayment);

        eventPublisher.publishEvent(
                new AutoPaymentDeletedEvent(
                        "AUTO_PAYMENT_DELETED",
                        autoPayment.getId(),
                        autoPayment.getCreatedAt(),
                        new AutoPaymentDetails(
                                autoPayment.getName(),
                                autoPayment.getAmount(),
                                autoPayment.getPeriod()
                        )
                )
        );
    }

    @Transactional(readOnly = true)
    public AutoPaymentResponse findById(UUID id) {
        return autoPaymentResponseMapper.toDto(autoPaymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("AutoPayment not found")));
    }

    @Transactional(readOnly = true)
    public Page<AutoPaymentResponse> findAll(AutoPaymentFilter filter, Pageable pageable) {
        return autoPaymentResponseMapper.toDtoPage(autoPaymentRepository.findByFilters(filter, pageable));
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
        autoPaymentRepository.save(autoPayment);
        eventPublisher.publishEvent(
                new AutoPaymentExecutedEvent(
                        "AUTO_PAYMENT_EXECUTED",
                        autoPayment.getId(),
                        autoPayment.getCreatedAt(),
                        new AutoPaymentDetails(
                                autoPayment.getName(),
                                autoPayment.getAmount(),
                                autoPayment.getPeriod()
                        )
                )
        );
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
