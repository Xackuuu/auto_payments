package com.auto_payments.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AutoPaymentPeriodValidator.class)
@Documented
public @interface ValidAutoPaymentPeriod {

    String message() default "Invalid auto payment period";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
