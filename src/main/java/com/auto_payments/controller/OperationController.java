package com.auto_payments.controller;

import com.auto_payments.dto.OperationResponse;
import com.auto_payments.model.PageResponse;
import com.auto_payments.model.mapper.OperationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OperationController {

    private final OperationMapper operationMapper;

    @GetMapping("/operations/{uuid}")
    public ResponseEntity<OperationResponse> getOperationById(@PathVariable UUID uuid) {
        //TODO тут должна быть логика операций
        return ResponseEntity.status(200).body(operationMapper.toDto(null));
    }


    @GetMapping("/auto-payments/{uuid}/operations")
    public PageResponse<OperationResponse> getOperationsPage(
            @PathVariable UUID uuid,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
//        Page<AutoPaymentResponse> pageable =
        //TODO тут должна быть логика операций
        return PageResponse.from(null);
    }
}
