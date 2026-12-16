package com.auto_payments.model;

import java.util.Map;
import java.util.Set;

public enum AutoPaymentStatus {
    ACTIVE, PAUSED, COMPLETED, FAILED;

    private static final Map<AutoPaymentStatus, Set<AutoPaymentStatus>> ALLOWED = Map.of(
            ACTIVE, Set.of(PAUSED),
            PAUSED, Set.of(ACTIVE),
            FAILED, Set.of(ACTIVE)
    );

    public boolean canTransitionTo(AutoPaymentStatus target) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(target);
    }

    public void validateTransitionTo(AutoPaymentStatus target) {
        if (!canTransitionTo(target)) {
            throw new IllegalStateException("Transition " + this + " -> " + target + " is not allowed");
        }
    }
}
