package com.auto_payments.aspect;

import com.auto_payments.model.AutoPayment;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Slf4j
@Component
public class AuditingAspect {

    @AfterReturning(
            pointcut = "execution(* com.auto_payments.service.AutoPaymentService.update*(..))",
            returning = "result"
    )
    public void logAfterSuccessfulUpdate(JoinPoint joinPoint, Object result) {
        if (result instanceof AutoPayment updatedAutoPayment) {
            log.info("Updated AutoPayment with ID: {} at: {}", updatedAutoPayment.getId(), updatedAutoPayment.getUpdatedAt());
        }
    }
}
