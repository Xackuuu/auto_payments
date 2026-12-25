package com.auto_payments.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Around("execution(* com.auto_payments.service.*.*(..))")
    public Object logAroundServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        try {
            Object result = joinPoint.proceed();
            long endTime = System.currentTimeMillis() - startTime;

            log.info("Service method {} executed in {} ms", joinPoint.getSignature().getName(), endTime);
            return result;
        } catch (Throwable ex) {
            log.error("Service method {} failed: {}", joinPoint.getSignature().getName(), ex.fillInStackTrace().toString());
            throw ex;
        }
    }

}
