package com.auto_payments.validation;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.model.Period;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AutoPaymentPeriodValidator implements ConstraintValidator<ValidAutoPaymentPeriod, AutoPaymentCreateRequest> {
    @Override
    public void initialize(ValidAutoPaymentPeriod constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(AutoPaymentCreateRequest req, ConstraintValidatorContext ctx) {
        if (req == null) return true;

        if (req.period() == null) return true;

        if (req.period() == Period.CUSTOM) {
            Long interval = req.customIntervalSeconds();
            if (interval == null || interval <= 0) {
                ctx.disableDefaultConstraintViolation();
                ctx.buildConstraintViolationWithTemplate(
                                "If period is CUSTOM, customIntervalSeconds must be greater than 0")
                        .addPropertyNode("customIntervalSeconds")
                        .addConstraintViolation();
                return false;
            }
        }
        return true;
    }
}
