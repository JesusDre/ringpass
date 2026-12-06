package com.ringpass.security;

import com.ringpass.model.Role;

/** Usuario autenticado de la petición actual (sale del JWT y se confirma contra la base). */
public record AuthUser(Long id, String email, Role role, int tokenVersion) {}
