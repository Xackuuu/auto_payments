package com.auto_payments.dto.rs;

public record ErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        String instance
) {
}
