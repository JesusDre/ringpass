package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.dto.OrderDtos.CardRequest;
import com.ringpass.model.Payment;
import com.ringpass.model.PaymentMethod;
import com.ringpass.payment.PaymentGateway;
import com.ringpass.payment.PaymentGateway.Card;
import com.ringpass.payment.PaymentGateway.ChargeRequest;
import com.ringpass.payment.PaymentGateway.ChargeResult;
import com.ringpass.payment.SandboxGateway;
import com.ringpass.repository.PaymentMethodRepository;
import com.ringpass.repository.PaymentRepository;
import com.ringpass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/** Cobro único para boletos y donaciones. Los rechazos se registran y responden 402 con el motivo. */
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentMethodRepository methods;
    private final PaymentRepository payments;
    private final UserRepository users;
    private final PaymentGateway gateway;
    private final PaymentRecorder recorder;

    /** Debe llamarse dentro de la transacción de la compra o donación. */
    public Payment charge(Long userId, String methodCode, CardRequest cardReq, BigDecimal amount,
                          String idempotencyKey, String description) {
        PaymentMethod method = methods.findByCodeAndActiveTrue(methodCode)
                .orElseThrow(() -> new FieldException("paymentMethod", "Ese método de pago no está disponible."));
        Card card = null;
        if (SandboxGateway.CARD.equals(method.getCode())) {
            if (cardReq == null) throw new FieldException("card.number", "Escribe los datos de la tarjeta.");
            card = new Card(cardReq.number(), cardReq.holder(), Integer.parseInt(cardReq.expMonth()),
                    2000 + Integer.parseInt(cardReq.expYear()), cardReq.cvv());
        }
        ChargeResult r = gateway.charge(new ChargeRequest(method.getCode(), amount, card, description));
        Payment p = new Payment();
        p.setIdempotencyKey(idempotencyKey);
        p.setUser(users.getReferenceById(userId));
        p.setMethod(method);
        p.setAmount(amount);
        p.setLast4(r.last4());
        p.setBrand(r.brand());
        p.setProviderRef(r.providerRef());
        if (!r.approved()) {
            p.setStatus("DECLINED");
            p.setDeclineReason(r.declineReason());
            recorder.saveDeclined(p);
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, r.declineReason());
        }
        p.setStatus("APPROVED");
        return payments.save(p);
    }

    /** Reembolsa un pago aprobado en la pasarela y lo marca como reembolsado. */
    public boolean refund(Payment p) {
        if (!"APPROVED".equals(p.getStatus())) return false;
        if (!gateway.refund(p.getProviderRef(), p.getAmount())) return false;
        p.setStatus("REFUNDED");
        return true;
    }
}
