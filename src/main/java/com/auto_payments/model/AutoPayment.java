package com.auto_payments.model;

import com.auto_payments.exception.InvalidStatusTransitionException;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter @Setter
@Entity
@Table(name = "auto_payments", indexes = {
        @Index(name = "idx_auto_payment_status", columnList = "status"),
        @Index(name = "idx_auto_payment_next_execution", columnList = "next_execution_at"),
        @Index(name = "idx_auto_payment_period", columnList = "period")
})
public class AutoPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    @NotNull(message = "Amount must be positive")
    private BigDecimal amount;

    @Column(name = "currency", length = 3, nullable = false)
    @NotNull(message = "Currency must be one of RUB, USD, EUR")
    private String currency;

    @Enumerated(value = EnumType.STRING)
    @Column(name = "period", nullable = false)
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

    @OneToMany(mappedBy = "autoPayment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Operation> operationEntities = new ArrayList<>();

    @Version
    private int version;

    @PrePersist
    private void setCreatedAt() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
        status = AutoPaymentStatus.ACTIVE;

        if (period == Period.CUSTOM && customIntervalSeconds == null) {
            throw  new IllegalArgumentException("customIntervalSeconds` должно быть > 0 для `CUSTOM");
        }
    }

    @PreUpdate
    private void setUpdatedAt() {
        updatedAt = LocalDateTime.now();

        if (period == Period.CUSTOM && customIntervalSeconds == null) {
            throw  new IllegalArgumentException("customIntervalSeconds` должно быть > 0 для `CUSTOM");
        }
    }


    public void addOperation(Operation op) {
        operationEntities.add(op);
        op.setAutoPayment(this);
        op.setAutoPaymentId(this.getId());
    }

    public void removeOperation(Operation op) {
        operationEntities.remove(op);
        op.setAutoPayment(null);
        op.setAutoPaymentId(null);
    }

    public void transitionStatus(AutoPaymentStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException("Cannot transition from " + status + " to " + target);
        }
        this.status = target;
    }
}
