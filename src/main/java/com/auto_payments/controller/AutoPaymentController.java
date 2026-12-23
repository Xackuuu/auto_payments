package com.auto_payments.controller;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.dto.rq.AutoPaymentFilter;
import com.auto_payments.dto.rq.AutoPaymentStatusUpdateRequest;
import com.auto_payments.dto.rq.AutoPaymentUpdateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.dto.rs.AutoPaymentUpdateStatusResponse;
import com.auto_payments.model.PageResponse;
import com.auto_payments.service.AutoPaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AutoPaymentController {

    private final AutoPaymentService autoPaymentService;

    @PostMapping("/auto-payments")
    public ResponseEntity<AutoPaymentResponse> createAutoPayment(@Valid @RequestBody AutoPaymentCreateRequest request) {
        return ResponseEntity.status(201).body(autoPaymentService.create(request));
    }

    @GetMapping("/auto-payments/{id}")
    public ResponseEntity<AutoPaymentResponse> getAutoPaymentById(@PathVariable UUID id) {
        return ResponseEntity.status(200).body(autoPaymentService.findById(id));
    }

    @GetMapping("/auto-payments")
    public PageResponse<AutoPaymentResponse> getAutoPaymentPage(
            AutoPaymentFilter filter, Pageable pageable
    ) {
        return PageResponse.from(autoPaymentService.findAll(filter, pageable));
    }

    @PutMapping("/auto-payments/{id}")
    public ResponseEntity<AutoPaymentResponse> updateAutoPayment(@PathVariable UUID id,
                                                                 @Valid @RequestBody AutoPaymentUpdateRequest request) {
        return ResponseEntity.status(200).body(autoPaymentService.update(request, id));
    }

    @DeleteMapping("/auto-payments/{id}")
    public ResponseEntity<Void> deleteAutoPayment(@PathVariable UUID id) {
        autoPaymentService.delete(id);
        return ResponseEntity.status(204).build();
    }

    @PatchMapping("/auto-payments/{id}")
    public ResponseEntity<AutoPaymentUpdateStatusResponse> updateAutoPaymentStatus(
            @PathVariable UUID id,
            @Valid @RequestBody AutoPaymentStatusUpdateRequest request) {
        return ResponseEntity.status(200).body(autoPaymentService.update(request, id));
    }

}
