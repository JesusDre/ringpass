package com.ringpass.web;

import com.ringpass.common.PageResponse;
import com.ringpass.dto.CatalogDtos.ActiveRequest;
import com.ringpass.dto.UserAdminDtos.AccountDto;
import com.ringpass.dto.UserAdminDtos.NewAccountRequest;
import com.ringpass.dto.UserAdminDtos.NewAccountResponse;
import com.ringpass.model.Role;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Usuarios y organizadores. Solo SuperAdmin. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize(Roles.SUPERADMIN)
@RequiredArgsConstructor
public class UserAdminController {
    private final AccountService accounts;

    @GetMapping("/users")
    public PageResponse<AccountDto> users(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) Role role,
                                          @RequestParam(required = false) Boolean active,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return accounts.search(q, role, active, page, size);
    }

    @PostMapping("/organizers") @ResponseStatus(HttpStatus.CREATED)
    public NewAccountResponse createOrganizer(@Valid @RequestBody NewAccountRequest r) {
        return accounts.createOrganizer(r);
    }

    @PatchMapping("/users/{id}/active")
    public AccountDto setActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest r) {
        return accounts.setActive(id, r.active(), CurrentUser.get().id());
    }
}
