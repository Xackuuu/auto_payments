package com.auto_payments.dto;

import com.auto_payments.model.AutoPaymentStatus;
import jakarta.validation.constraints.Pattern;

public record StatusUpdateRequest(
        @Pattern(regexp = "^(ACTIVE|PAUSED)$", message = "Payment status must be ACTIVE or PAUSED") AutoPaymentStatus status
        ) {
}
