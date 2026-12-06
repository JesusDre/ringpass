package com.ringpass.model;

/** Roles de RingPass. */
public enum Role {
    /** Administra catálogos, usuarios, habilitación de eventos y liquidaciones. */
    SUPERADMIN,
    /** Promotor: configura la venta de sus eventos y ve sus reportes. */
    ORGANIZER,
    /** Taquillero: valida boletos en la puerta. */
    STAFF,
    /** Aficionado: compra boletos y dona. */
    FAN
}
