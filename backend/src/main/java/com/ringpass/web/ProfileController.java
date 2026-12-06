package com.ringpass.web;

import com.ringpass.dto.AuthDtos.AuthResponse;
import com.ringpass.dto.AuthDtos.PasswordChangeRequest;
import com.ringpass.dto.AuthDtos.ProfileRequest;
import com.ringpass.dto.AuthDtos.UserDto;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Perfil propio. Disponible para cualquier rol con sesión iniciada. */
@RestController
@RequestMapping("/api/me")
@PreAuthorize(Roles.AUTHENTICATED)
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profile;

    @PutMapping
    public UserDto update(@Valid @RequestBody ProfileRequest r) {
        return profile.update(CurrentUser.get().id(), r);
    }

    @PutMapping("/password")
    public AuthResponse changePassword(@Valid @RequestBody PasswordChangeRequest r) {
        return profile.changePassword(CurrentUser.get().id(), r);
    }
}
