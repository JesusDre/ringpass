package com.ringpass.web;

import com.ringpass.common.PageResponse;
import com.ringpass.dto.PublicEventDtos.EventCard;
import com.ringpass.dto.PublicEventDtos.EventDetail;
import com.ringpass.security.Roles;
import com.ringpass.dto.DonationDtos.EventDonations;
import com.ringpass.service.DonationService;
import com.ringpass.service.PublicEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Catálogo público de eventos. No requiere sesión. */
@RestController
@RequestMapping("/api/events")
@PreAuthorize(Roles.PUBLIC)
@RequiredArgsConstructor
public class PublicEventsController {
    private final PublicEventService events;
    private final DonationService donations;

    @GetMapping
    public PageResponse<EventCard> catalog(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) String state,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "12") int size) {
        return events.catalog(q, state, from, to, page, size);
    }

    @GetMapping("/states")
    public List<String> states() { return events.states(); }

    @GetMapping("/{eventId}")
    public EventDetail detail(@PathVariable Long eventId) { return events.detail(eventId); }

    /** Lo recaudado por peleador y los últimos mensajes públicos (RF-34). */
    @GetMapping("/{eventId}/donations")
    public EventDonations donations(@PathVariable Long eventId) { return donations.forEvent(eventId); }
}
