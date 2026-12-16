package com.auto_payments.controller;

import com.auto_payments.dto.AutoPaymentCreateRequest;
import com.auto_payments.dto.AutoPaymentResponse;
import com.auto_payments.dto.AutoPaymentUpdateRequest;
import com.auto_payments.dto.StatusUpdateRequest;
import com.auto_payments.model.AutoPayment;
import com.auto_payments.model.PageResponse;
import com.auto_payments.model.mapper.AutoPaymentCreateMapper;
import com.auto_payments.model.mapper.AutoPaymentUpdateMapper;
import com.auto_payments.model.mapper.AutoPaymentUpdateStatusMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AutoPaymentController {

    private final AutoPaymentCreateMapper autoPaymentautoPaymentCreateMapper;
    private final AutoPaymentUpdateMapper autoPaymentUpdateMapper;
    private final AutoPaymentUpdateStatusMapper autoPaymentUpdateStatusMapper;

    @PostMapping("/auto-payments")
    public ResponseEntity<AutoPaymentResponse> createAutoPayment(@Valid @RequestBody AutoPaymentCreateRequest request) {
        AutoPayment autoPayment = autoPaymentautoPaymentCreateMapper.toEntity(request);
        //TODO тут должна быть логика создания автоплатежа

        return ResponseEntity.status(201).body(autoPaymentautoPaymentCreateMapper.toDto(autoPayment));
    }

    @GetMapping("/auto-payments/{uuid}")
    public ResponseEntity<AutoPaymentResponse> getAutoPayment(@PathVariable UUID uuid) {
        //TODO тут должна быть логика получения автоплатежа

        return ResponseEntity.status(200).body(null);
    }

    @GetMapping("/auto-payments")
    public PageResponse<AutoPaymentResponse> getAutoPaymentPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
//        Page<AutoPaymentResponse> pageable =
        //TODO тут должна быть логика получения списка автоплатежей
        return PageResponse.from(null);
    }

    @PutMapping("/auto-payments/{uuid}")
    public ResponseEntity<AutoPaymentResponse> updateAutoPayment(@PathVariable UUID uuid,
                                                                 @Valid @RequestBody AutoPaymentUpdateRequest request) {
        //TODO тут должна быть логика обновления автоплатежа
//        AutoPayment autoPayment = autoPaymentUpdateMapper.toEntity(request);
        return ResponseEntity.status(200).body(autoPaymentUpdateMapper.toDto(null));
    }

    @DeleteMapping("/auto-payments/{uuid}")
    public ResponseEntity<Void> deleteAutoPayment(@PathVariable UUID uuid) {
        //TODO тут должна быть логика удаления автоплатежа
        return ResponseEntity.status(204).build();
    }

    @PatchMapping("/auto-payments/{uuid}")
    public ResponseEntity<AutoPaymentResponse> updateAutoPaymentStatus(
            @PathVariable UUID uuid,
            @RequestBody StatusUpdateRequest request) {
        //TODO тут должна быть логика обновления статуса автоплатежа
        return ResponseEntity.status(200).body(autoPaymentUpdateStatusMapper.toDto(null));
    }

}
