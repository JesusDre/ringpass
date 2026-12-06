package com.ringpass.model;

/** Estado de la venta de boletos de un evento. */
public enum SalesStatus {
    /** Habilitado por el SuperAdmin; el organizador aún configura zonas y precios. */
    DRAFT,
    ON_SALE,
    PAUSED,
    /** Terminó la ventana de venta o ya pasó el evento. */
    CLOSED,
    /** El evento se canceló en RingMatch. */
    CANCELLED
}
