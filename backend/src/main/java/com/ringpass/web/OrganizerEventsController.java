package com.ringpass.web;

import com.ringpass.dto.EventSalesDtos.RingMatchEventDto;
import com.ringpass.dto.SalesConfigDtos.*;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.EventSalesService;
import com.ringpass.service.SalesConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Eventos asignados al organizador en sesión y la configuración de su venta. */
@RestController
@RequestMapping("/api/organizer")
@PreAuthorize(Roles.ORGANIZER)
@RequiredArgsConstructor
public class OrganizerEventsController {
    private final EventSalesService eventSales;
    private final SalesConfigService config;

    @GetMapping("/events")
    public List<RingMatchEventDto> mine() {
        return eventSales.mine(CurrentUser.get().id());
    }

    @GetMapping("/zone-types")
    public List<ZoneTypeOption> zoneTypes() { return config.zoneTypeOptions(); }

    @GetMapping("/events/{eventId}/sales")
    public SalesConfig get(@PathVariable Long eventId) { return config.get(CurrentUser.get().id(), eventId); }

    @PutMapping("/events/{eventId}/zones")
    public SalesConfig zones(@PathVariable Long eventId, @Valid @RequestBody ZonesRequest r) {
        return config.saveZones(CurrentUser.get().id(), eventId, r);
    }

    @PutMapping("/events/{eventId}/settings")
    public SalesConfig settings(@PathVariable Long eventId, @Valid @RequestBody SettingsRequest r) {
        return config.saveSettings(CurrentUser.get().id(), eventId, r);
    }

    @PatchMapping("/events/{eventId}/status")
    public SalesConfig status(@PathVariable Long eventId, @Valid @RequestBody StatusRequest r) {
        return config.changeStatus(CurrentUser.get().id(), eventId, r.action());
    }

    @PutMapping("/events/{eventId}/staff")
    public SalesConfig staff(@PathVariable Long eventId, @Valid @RequestBody StaffRequest r) {
        return config.saveStaff(CurrentUser.get().id(), eventId, r);
    }
}
