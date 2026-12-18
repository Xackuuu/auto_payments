package com.auto_payments.controller;

import com.auto_payments.dto.rs.OperationResponse;
import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.PageResponse;
import com.auto_payments.service.OperationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OperationController {

    private final OperationService operationService;

    @GetMapping("/operations/{id}")
    public ResponseEntity<OperationResponse> getOperationById(@PathVariable UUID id) {
        return ResponseEntity.status(200).body(operationService.getById(id));
    }


    @GetMapping("/auto-payments/{id}/operations")
    public PageResponse<OperationResponse> getOperationsPage(
            @PathVariable UUID id,
            @RequestParam(required = false) AutoPaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PageResponse.from(operationService.findAllByAutoPaymentId(id, PageRequest.of(page, size)));
    }
}
