package com.auto_payments.dto;

public record ErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        String instance
) {
}
