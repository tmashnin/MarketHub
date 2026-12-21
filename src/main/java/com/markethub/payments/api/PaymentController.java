package com.markethub.payments.api;

import com.markethub.payments.service.PaymentService;
import com.markethub.payments.service.PaymentService.PaymentView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
@Validated
public class PaymentController {
    private final PaymentService payments;
    public PaymentController(PaymentService payments) { this.payments = payments; }
    public record PaymentRequest(@NotBlank @Pattern(regexp="test-success|test-decline") String testToken) {}

    @PostMapping("/{orderId}/payments")
    public PaymentView pay(@PathVariable UUID orderId,
                           @RequestHeader("Idempotency-Key") String key,
                           @Valid @RequestBody PaymentRequest request) {
        return payments.pay(orderId, key, request.testToken());
    }
}
