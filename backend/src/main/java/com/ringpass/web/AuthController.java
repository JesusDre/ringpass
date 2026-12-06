package com.ringpass.web;

import com.ringpass.dto.AuthDtos.AuthResponse;
import com.ringpass.dto.AuthDtos.LoginRequest;
import com.ringpass.dto.AuthDtos.RegisterRequest;
import com.ringpass.dto.AuthDtos.UserDto;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
        return auth.register(r);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) {
        return auth.login(r);
    }

    /** Usuario de la sesión actual (el frontend lo pide al recargar la página). */
    @GetMapping("/me")
    @PreAuthorize(Roles.AUTHENTICATED)
    public UserDto me() {
        return auth.me(CurrentUser.get().id());
    }
}
