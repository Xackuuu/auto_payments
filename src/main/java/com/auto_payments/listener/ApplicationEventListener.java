package com.auto_payments.listener;

import com.auto_payments.event.AutoPaymentCreatedEvent;
import com.auto_payments.event.AutoPaymentDeletedEvent;
import com.auto_payments.event.AutoPaymentExecutedEvent;
import com.auto_payments.event.AutoPaymentStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class ApplicationEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAutoPaymentCreated(AutoPaymentCreatedEvent event) {
        log.info(event.toString());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAutoPaymentDeleted(AutoPaymentDeletedEvent event) {
        log.info(event.toString());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAutoPaymentStatusChanged(AutoPaymentStatusChangedEvent event) {
        log.info(event.toString());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAutoPaymentExecuted(AutoPaymentExecutedEvent event) {
        log.info(event.toString());
    }
}
