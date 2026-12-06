package com.ringpass.support;

import com.ringpass.security.Roles;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints SOLO de pruebas para verificar la matriz de permisos.
 * Los de /api/rbac-prueba/* solo tienen la regla "con sesión" en la URL: si dan 403 a otro rol
 * es porque @PreAuthorize sí se aplica.
 */
@RestController
public class RbacProbeController {
    @GetMapping("/api/admin/rbac-prueba") @PreAuthorize(Roles.SUPERADMIN)
    public Map<String, String> admin() { return Map.of("ok", "admin"); }

    @GetMapping("/api/organizer/rbac-prueba") @PreAuthorize(Roles.ORGANIZER)
    public Map<String, String> organizer() { return Map.of("ok", "organizer"); }

    @GetMapping("/api/staff/rbac-prueba") @PreAuthorize(Roles.STAFF)
    public Map<String, String> staff() { return Map.of("ok", "staff"); }

    @GetMapping("/api/rbac-prueba/fan") @PreAuthorize(Roles.FAN)
    public Map<String, String> fan() { return Map.of("ok", "fan"); }

    /** Sin @PreAuthorize a propósito, para comprobar que el candado de URL funciona solo. */
    @GetMapping("/api/admin/rbac-prueba-solo-url")
    public Map<String, String> adminOnlyUrl() { return Map.of("ok", "admin-url"); }
}
