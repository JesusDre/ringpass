package com.ringpass.web;

import com.ringpass.dto.HoldDtos.HoldDto;
import com.ringpass.dto.HoldDtos.HoldRequest;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.HoldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Apartados del aficionado en sesión. */
@RestController
@RequestMapping("/api/holds")
@PreAuthorize(Roles.FAN)
@RequiredArgsConstructor
public class HoldController {
    private final HoldService holds;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public HoldDto create(@Valid @RequestBody HoldRequest r) { return holds.create(CurrentUser.get().id(), r); }

    @GetMapping("/{id}")
    public HoldDto get(@PathVariable Long id) { return holds.get(CurrentUser.get().id(), id); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable Long id) { holds.release(CurrentUser.get().id(), id); }
}
