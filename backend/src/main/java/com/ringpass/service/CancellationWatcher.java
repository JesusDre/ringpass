package com.ringpass.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tareas programadas: cancelaciones en RingMatch (RF-13) y vencimiento de apartados (RF-22). */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "ringpass.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class CancellationWatcher {
    private final EventSalesService eventSales;
    private final HoldService holds;

    /** Cada minuto marca como vencidos los apartados que pasaron sus 10 minutos. */
    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT1M")
    public void expireHolds() {
        try {
            holds.expireOld();
        } catch (RuntimeException e) {
            log.error("No se pudieron vencer los apartados", e);
        }
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "${ringpass.jobs.cancellation-check:PT5M}")
    public void check() {
        try {
            int n = eventSales.suspendCancelledEvents();
            if (n > 0) log.info("Ventas suspendidas por cancelación en RingMatch: {}", n);
        } catch (RuntimeException e) {
            // Si la base de RingMatch no responde se reintenta en la siguiente vuelta.
            log.error("No se pudo revisar cancelaciones en RingMatch", e);
        }
    }
}
