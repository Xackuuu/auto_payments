package com.auto_payments.dto.rq;

import com.auto_payments.model.AutoPaymentStatus;
import jakarta.validation.constraints.NotNull;

public record AutoPaymentStatusUpdateRequest(
        @NotNull(message = "Payment status must be ACTIVE or PAUSED") AutoPaymentStatus status
        ) {
}
