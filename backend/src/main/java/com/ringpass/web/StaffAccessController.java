package com.ringpass.web;

import com.ringpass.dto.AccessDtos.StaffEvent;
import com.ringpass.dto.AccessDtos.ValidateRequest;
import com.ringpass.dto.AccessDtos.ValidateResponse;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.AccessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Taquilla: eventos asignados y validación de boletos. Solo taquilleros. */
@RestController
@RequestMapping("/api/staff")
@PreAuthorize(Roles.STAFF)
@RequiredArgsConstructor
public class StaffAccessController {
    private final AccessService access;

    @GetMapping("/events")
    public List<StaffEvent> events() { return access.myEvents(CurrentUser.get().id()); }

    @PostMapping("/validate")
    public ValidateResponse validate(@Valid @RequestBody ValidateRequest r) {
        return access.validate(CurrentUser.get().id(), r);
    }
}
