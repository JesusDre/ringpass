package com.ringpass.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Locale;

/** Utilidades para búsquedas paginadas. */
public final class Search {
    private Search() {}

    public static final int MAX_SIZE = 100;

    /** Texto de búsqueda como patrón LIKE en minúsculas, o null si viene vacío. */
    public static String like(String q) {
        if (q == null || q.isBlank()) return null;
        String clean = q.trim().toLowerCase(Locale.ROOT).replace("\\", "").replace("%", "").replace("_", "");
        return clean.isEmpty() ? null : "%" + clean + "%";
    }

    public static Pageable page(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_SIZE), sort);
    }
}
