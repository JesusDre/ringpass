package com.ringpass.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regla del proyecto: todo endpoint de /api declara quién puede usarlo con @PreAuthorize
 * (en el método o en la clase). Solo login y registro son públicos.
 * Si un issue futuro agrega un endpoint sin rol, esta prueba (y el pipeline de Jenkins) falla.
 */
@SpringBootTest
@ActiveProfiles("test")
class EndpointsProtegidosTest {
    static final Set<String> PUBLICOS = Set.of("/api/auth/login", "/api/auth/register");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping mapping;

    @Test
    void todoEndpointDeLaApiDeclaraSuRol() {
        List<String> sinRol = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : mapping.getHandlerMethods().entrySet()) {
            Set<String> paths = e.getKey().getPatternValues();
            HandlerMethod h = e.getValue();
            boolean esApi = paths.stream().anyMatch(p -> p.startsWith("/api/"));
            boolean esPrueba = h.getBeanType().getPackageName().endsWith(".support");
            if (!esApi || esPrueba || PUBLICOS.containsAll(paths)) continue;

            boolean protegido = AnnotatedElementUtils.hasAnnotation(h.getMethod(), PreAuthorize.class)
                    || AnnotatedElementUtils.hasAnnotation(h.getBeanType(), PreAuthorize.class);
            if (!protegido) sinRol.add(paths + " -> " + h.getBeanType().getSimpleName() + "." + h.getMethod().getName());
        }
        assertThat(sinRol).as("Endpoints sin @PreAuthorize").isEmpty();
    }
}
