package com.auto_payments.event;

import java.time.LocalDateTime;
import java.util.UUID;

public record AutoPaymentCreatedEvent(
        String eventType,
        UUID autoPaymentId,
        LocalDateTime timestamp,
        AutoPaymentDetails details
) {
}
