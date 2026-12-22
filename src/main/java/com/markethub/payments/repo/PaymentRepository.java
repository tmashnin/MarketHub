package com.markethub.payments.repo;

import com.markethub.payments.domain.Payment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByOrder_IdAndIdempotencyKey(UUID orderId, String idempotencyKey);
}
