package com.ringpass.service;

import com.ringpass.model.Payment;
import com.ringpass.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Guarda pagos rechazados en su propia transacción: quedan registrados aunque la compra no siga. */
@Component
@RequiredArgsConstructor
public class PaymentRecorder {
    private final PaymentRepository payments;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveDeclined(Payment p) {
        payments.save(p);
    }
}
