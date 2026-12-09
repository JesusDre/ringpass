package com.ringpass.web;

import com.ringpass.dto.ReportDtos.Dashboard;
import com.ringpass.dto.ReportDtos.EventReport;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/** Reportes del organizador y tablero del SuperAdmin, con exportación a CSV. */
@RestController
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reports;

    @GetMapping("/api/organizer/events/{eventId}/report")
    @PreAuthorize(Roles.ORGANIZER)
    public EventReport report(@PathVariable Long eventId) {
        return reports.forOrganizer(CurrentUser.get().id(), eventId);
    }

    @GetMapping("/api/organizer/events/{eventId}/report.csv")
    @PreAuthorize(Roles.ORGANIZER)
    public ResponseEntity<byte[]> reportCsv(@PathVariable Long eventId) {
        return csv(reports.eventCsv(reports.forOrganizer(CurrentUser.get().id(), eventId)), "reporte-evento-" + eventId + ".csv");
    }

    @GetMapping("/api/admin/dashboard")
    @PreAuthorize(Roles.SUPERADMIN)
    public Dashboard dashboard() { return reports.dashboard(); }

    @GetMapping("/api/admin/dashboard/events.csv")
    @PreAuthorize(Roles.SUPERADMIN)
    public ResponseEntity<byte[]> dashboardCsv() {
        return csv(reports.dashboardCsv(reports.dashboard()), "ventas-por-evento.csv");
    }

    /** CSV en UTF-8 con BOM para que Excel muestre bien los acentos. */
    private static ResponseEntity<byte[]> csv(String body, String filename) {
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] text = body.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[bom.length + text.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(text, 0, out, bom.length, text.length);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(out);
    }
}
