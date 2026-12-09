package com.ringpass.security;

import com.ringpass.model.Role;
import com.ringpass.model.User;
import com.ringpass.repository.UserRepository;
import com.ringpass.support.RbacProbeController;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Matriz rol × endpoint: quién entra (200), quién no tiene permiso (403) y sin sesión (401). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RbacProbeController.class)
class RbacTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwt;

    String tokenFor(String role) {
        if (role.equals("ANONIMO")) return null;
        User u = new User();
        u.setEmail(role.toLowerCase() + "-" + UUID.randomUUID() + "@ringpass.test");
        u.setPasswordHash(encoder.encode("NoImporta123!"));
        u.setFirstName("Prueba");
        u.setLastName(role);
        u.setRole(Role.valueOf(role));
        users.save(u);
        return jwt.issue(u).value();
    }

    @ParameterizedTest(name = "{0} en {1} -> {2}")
    @CsvSource({
            // rol,        endpoint,                              esperado
            "SUPERADMIN,  /api/admin/rbac-prueba,                 200",
            "ORGANIZER,   /api/admin/rbac-prueba,                 403",
            "STAFF,       /api/admin/rbac-prueba,                 403",
            "FAN,         /api/admin/rbac-prueba,                 403",
            "ANONIMO,     /api/admin/rbac-prueba,                 401",

            "ORGANIZER,   /api/organizer/rbac-prueba,             200",
            "SUPERADMIN,  /api/organizer/rbac-prueba,             403",
            "STAFF,       /api/organizer/rbac-prueba,             403",
            "FAN,         /api/organizer/rbac-prueba,             403",
            "ANONIMO,     /api/organizer/rbac-prueba,             401",

            "STAFF,       /api/staff/rbac-prueba,                 200",
            "SUPERADMIN,  /api/staff/rbac-prueba,                 403",
            "ORGANIZER,   /api/staff/rbac-prueba,                 403",
            "FAN,         /api/staff/rbac-prueba,                 403",
            "ANONIMO,     /api/staff/rbac-prueba,                 401",

            // Solo @PreAuthorize (la URL solo pide sesión)
            "FAN,         /api/rbac-prueba/fan,                   200",
            "SUPERADMIN,  /api/rbac-prueba/fan,                   403",
            "ORGANIZER,   /api/rbac-prueba/fan,                   403",
            "STAFF,       /api/rbac-prueba/fan,                   403",
            "ANONIMO,     /api/rbac-prueba/fan,                   401",

            // Solo la regla de URL (sin @PreAuthorize)
            "SUPERADMIN,  /api/admin/rbac-prueba-solo-url,        200",
            "FAN,         /api/admin/rbac-prueba-solo-url,        403",

            // Perfil propio: cualquier rol con sesión
            "SUPERADMIN,  /api/me,                                200",
            "ORGANIZER,   /api/me,                                200",
            "STAFF,       /api/me,                                200",
            "FAN,         /api/me,                                200",
            "ANONIMO,     /api/me,                                401",
    })
    void matrizDePermisos(String role, String url, int expected) throws Exception {
        String token = tokenFor(role);
        var req = get(url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        var result = mvc.perform(req).andExpect(status().is(expected));
        if (expected == 403) {
            result.andExpect(jsonPath("$.message").value("No tienes permiso para realizar esta acción."));
        } else if (expected == 401) {
            result.andExpect(jsonPath("$.message").value("Debes iniciar sesión para continuar."));
        }
    }
}
