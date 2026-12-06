package com.ringpass.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Cada 5 minutos revisa si algún evento con venta se canceló en RingMatch (RF-13). */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "ringpass.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class CancellationWatcher {
    private final EventSalesService eventSales;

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
