package com.ringpass.security;

/**
 * Expresiones de @PreAuthorize por rol. Cada controlador declara quién puede usarlo; además,
 * SecurityConfig protege los prefijos de URL por rol (doble candado).
 *
 * <pre>
 *   /api/admin/**      SUPERADMIN
 *   /api/organizer/**  ORGANIZER
 *   /api/staff/**      STAFF
 *   resto de /api/**   con sesión (y cada endpoint precisa su rol con @PreAuthorize)
 * </pre>
 */
public final class Roles {
    private Roles() {}

    /** Público, sin sesión (catálogo de eventos). */
    public static final String PUBLIC = "permitAll()";
    public static final String AUTHENTICATED = "isAuthenticated()";
    public static final String SUPERADMIN = "hasRole('SUPERADMIN')";
    public static final String ORGANIZER = "hasRole('ORGANIZER')";
    public static final String STAFF = "hasRole('STAFF')";
    public static final String FAN = "hasRole('FAN')";
}
