package com.auto_payments.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter @Setter
@Table(name = "auto_payments")
public class AutoPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "amount", nullable = false)
    @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
    private BigDecimal amount;

    @Column(name = "currency", length = 3, nullable = false)
    @Pattern(regexp = "(RUB|USD|EUR)", message = "Currency must be one of RUB, USD, EUR")
    private String currency;

    @Enumerated(value = EnumType.STRING)
    @Column(name = "period", nullable = false)
    @Pattern(regexp = "^(DAY|WEEK|MONTH|YEAR|CUSTOM)$", message = "Period must be one of DAY, WEEK, MONTH, YEAR")
    private Period period;

    @Column(name = "custom_interval_seconds")
    @Positive(message = "Custom interval seconds must be positive")
    private Long customIntervalSeconds;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private AutoPaymentStatus status;

    @Column(name = "last_executed_at")
    private LocalDateTime lastExecutedAt;

    @Column(name = "next_execution_at")
    private LocalDateTime nextExecutionAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    private void setCreatedAt() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
        status = AutoPaymentStatus.ACTIVE;
    }

    @PreUpdate
    private void setUpdatedAt() {
        updatedAt = LocalDateTime.now();
    }
}
