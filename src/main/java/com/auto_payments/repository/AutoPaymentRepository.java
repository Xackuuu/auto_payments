package com.auto_payments.repository;

import com.auto_payments.model.AutoPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AutoPaymentRepository extends JpaRepository<AutoPayment, UUID> {

}
