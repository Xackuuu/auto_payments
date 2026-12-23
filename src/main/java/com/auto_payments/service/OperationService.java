package com.auto_payments.service;

import com.auto_payments.dto.rs.OperationResponse;
import com.auto_payments.exception.ResourceNotFoundException;
import com.auto_payments.model.Operation;
import com.auto_payments.model.mapper.OperationMapper;
import com.auto_payments.repository.OperationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OperationService {

    private final OperationRepository operationRepository;
    private final OperationMapper operationMapper;

    public Page<OperationResponse> findAllByAutoPaymentId(UUID autoPaymentId, Pageable pageable) {
        Page<Operation> page = operationRepository.findByAutoPaymentId(pageable, autoPaymentId);
        return page.map(operationMapper::toDto);
    }

    public OperationResponse getById(UUID id) {
        return operationMapper.toDto(operationRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Operation not found")));
    }

}
