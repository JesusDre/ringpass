package com.ringpass.web;

import com.ringpass.common.PageResponse;
import com.ringpass.dto.EventSalesDtos.EnableSalesRequest;
import com.ringpass.dto.EventSalesDtos.ReassignRequest;
import com.ringpass.dto.EventSalesDtos.RingMatchEventDto;
import com.ringpass.security.Roles;
import com.ringpass.service.EventSalesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Habilitar la venta de eventos de RingMatch. Solo SuperAdmin. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize(Roles.SUPERADMIN)
@RequiredArgsConstructor
public class EventSalesAdminController {
    private final EventSalesService eventSales;

    @GetMapping("/ringmatch-events")
    public PageResponse<RingMatchEventDto> upcoming(@RequestParam(required = false) String q,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        return eventSales.upcoming(q, page, size);
    }

    @PostMapping("/event-sales") @ResponseStatus(HttpStatus.CREATED)
    public RingMatchEventDto enable(@Valid @RequestBody EnableSalesRequest r) {
        return eventSales.enable(r);
    }

    @PutMapping("/event-sales/{id}")
    public RingMatchEventDto reassign(@PathVariable Long id, @Valid @RequestBody ReassignRequest r) {
        return eventSales.reassign(id, r);
    }
}
