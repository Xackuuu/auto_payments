package com.auto_payments.health;

import com.auto_payments.repository.AutoPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("activePayments")
@RequiredArgsConstructor
public class AutoPaymentHealthIndicator implements HealthIndicator {

    private final AutoPaymentRepository autoPaymentRepository;

    @Override
    public @Nullable Health health() {
        long countActive = autoPaymentRepository.countActive();
        try {
            if (countActive > 10000) {
                return Health.down()
                        .withDetail("activePayments", countActive)
                        .build();
            } else {
                return Health.up()
                        .withDetail("activePayments", countActive)
                        .build();
            }
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
