package com.ringpass.web;

import com.ringpass.dto.FeeDtos.FeeConfigDto;
import com.ringpass.dto.FeeDtos.FeeConfigRequest;
import com.ringpass.dto.FeeDtos.FeesOverview;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.FeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Cargos por servicio y comisión sobre donaciones. Solo SuperAdmin. */
@RestController
@RequestMapping("/api/admin/fees")
@PreAuthorize(Roles.SUPERADMIN)
@RequiredArgsConstructor
public class FeeAdminController {
    private final FeeService fees;

    @GetMapping
    public FeesOverview overview() { return fees.overview(); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public FeeConfigDto create(@Valid @RequestBody FeeConfigRequest r) {
        return fees.create(r, CurrentUser.get().id());
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { fees.deleteScheduled(id); }
}
