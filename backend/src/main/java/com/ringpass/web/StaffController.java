package com.ringpass.web;

import com.ringpass.common.PageResponse;
import com.ringpass.dto.CatalogDtos.ActiveRequest;
import com.ringpass.dto.UserAdminDtos.AccountDto;
import com.ringpass.dto.UserAdminDtos.NewAccountRequest;
import com.ringpass.dto.UserAdminDtos.NewAccountResponse;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Taquilleros del organizador en sesión. Solo Organizador. */
@RestController
@RequestMapping("/api/organizer/staff")
@PreAuthorize(Roles.ORGANIZER)
@RequiredArgsConstructor
public class StaffController {
    private final AccountService accounts;

    @GetMapping
    public PageResponse<AccountDto> list(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) Boolean active,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return accounts.myStaff(CurrentUser.get().id(), q, active, page, size);
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public NewAccountResponse create(@Valid @RequestBody NewAccountRequest r) {
        return accounts.createStaff(CurrentUser.get().id(), r);
    }

    @PatchMapping("/{id}/active")
    public AccountDto setActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest r) {
        return accounts.setStaffActive(CurrentUser.get().id(), id, r.active());
    }
}
