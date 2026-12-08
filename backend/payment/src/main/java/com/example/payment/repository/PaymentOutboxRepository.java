package com.example.payment.repository;

import com.example.payment.model.PaymentOutboxModel;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutboxModel, UUID> {
}
