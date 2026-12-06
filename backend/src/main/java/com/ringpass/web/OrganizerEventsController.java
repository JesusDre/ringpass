package com.ringpass.web;

import com.ringpass.dto.EventSalesDtos.RingMatchEventDto;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.EventSalesService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Eventos asignados al organizador en sesión. */
@RestController
@RequestMapping("/api/organizer/events")
@PreAuthorize(Roles.ORGANIZER)
@RequiredArgsConstructor
public class OrganizerEventsController {
    private final EventSalesService eventSales;

    @GetMapping
    public List<RingMatchEventDto> mine() {
        return eventSales.mine(CurrentUser.get().id());
    }
}
