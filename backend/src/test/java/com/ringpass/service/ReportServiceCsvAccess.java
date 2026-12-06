package com.ringpass.service;

/** Acceso de pruebas al formateador CSV (paquete privado). */
public final class ReportServiceCsvAccess {
    private ReportServiceCsvAccess() {}

    public static String csv(Object... cells) { return ReportService.csv(cells); }
}
