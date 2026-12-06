package com.ringpass.web;

import com.ringpass.common.PageResponse;
import com.ringpass.dto.CatalogDtos.*;
import com.ringpass.security.Roles;
import com.ringpass.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** CRUD de catálogos. Solo SuperAdmin. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize(Roles.SUPERADMIN)
@RequiredArgsConstructor
public class CatalogAdminController {
    private final CatalogService catalogs;

    // ---------- Recintos ----------
    @GetMapping("/venues")
    public PageResponse<VenueDto> venues(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) Boolean active,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return catalogs.venues(q, active, page, size);
    }

    @GetMapping("/venues/{id}")
    public VenueDto venue(@PathVariable Long id) { return catalogs.venue(id); }

    @PostMapping("/venues") @ResponseStatus(HttpStatus.CREATED)
    public VenueDto createVenue(@Valid @RequestBody VenueRequest r) { return catalogs.createVenue(r); }

    @PutMapping("/venues/{id}")
    public VenueDto updateVenue(@PathVariable Long id, @Valid @RequestBody VenueRequest r) {
        return catalogs.updateVenue(id, r);
    }

    @PatchMapping("/venues/{id}/active")
    public VenueDto venueActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest r) {
        return catalogs.setVenueActive(id, r.active());
    }

    @DeleteMapping("/venues/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVenue(@PathVariable Long id) { catalogs.deleteVenue(id); }

    // ---------- Tipos de zona ----------
    @GetMapping("/zone-types")
    public PageResponse<ZoneTypeDto> zoneTypes(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) Boolean active,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return catalogs.zoneTypes(q, active, page, size);
    }

    @GetMapping("/zone-types/{id}")
    public ZoneTypeDto zoneType(@PathVariable Long id) { return catalogs.zoneType(id); }

    @PostMapping("/zone-types") @ResponseStatus(HttpStatus.CREATED)
    public ZoneTypeDto createZoneType(@Valid @RequestBody ZoneTypeRequest r) { return catalogs.createZoneType(r); }

    @PutMapping("/zone-types/{id}")
    public ZoneTypeDto updateZoneType(@PathVariable Long id, @Valid @RequestBody ZoneTypeRequest r) {
        return catalogs.updateZoneType(id, r);
    }

    @PatchMapping("/zone-types/{id}/active")
    public ZoneTypeDto zoneTypeActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest r) {
        return catalogs.setZoneTypeActive(id, r.active());
    }

    @DeleteMapping("/zone-types/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteZoneType(@PathVariable Long id) { catalogs.deleteZoneType(id); }

    // ---------- Métodos de pago ----------
    @GetMapping("/payment-methods")
    public PageResponse<PaymentMethodDto> paymentMethods(@RequestParam(required = false) String q,
                                                         @RequestParam(required = false) Boolean active,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return catalogs.paymentMethods(q, active, page, size);
    }

    @GetMapping("/payment-methods/{id}")
    public PaymentMethodDto paymentMethod(@PathVariable Long id) { return catalogs.paymentMethod(id); }

    @PostMapping("/payment-methods") @ResponseStatus(HttpStatus.CREATED)
    public PaymentMethodDto createPaymentMethod(@Valid @RequestBody PaymentMethodRequest r) {
        return catalogs.createPaymentMethod(r);
    }

    @PutMapping("/payment-methods/{id}")
    public PaymentMethodDto updatePaymentMethod(@PathVariable Long id, @Valid @RequestBody PaymentMethodRequest r) {
        return catalogs.updatePaymentMethod(id, r);
    }

    @PatchMapping("/payment-methods/{id}/active")
    public PaymentMethodDto paymentMethodActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest r) {
        return catalogs.setPaymentMethodActive(id, r.active());
    }

    @DeleteMapping("/payment-methods/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePaymentMethod(@PathVariable Long id) { catalogs.deletePaymentMethod(id); }
}
