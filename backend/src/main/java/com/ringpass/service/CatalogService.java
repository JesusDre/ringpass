package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.common.PageResponse;
import com.ringpass.common.Search;
import com.ringpass.dto.CatalogDtos.*;
import com.ringpass.model.PaymentMethod;
import com.ringpass.model.Venue;
import com.ringpass.model.ZoneType;
import com.ringpass.repository.PaymentMethodRepository;
import com.ringpass.repository.VenueRepository;
import com.ringpass.repository.ZoneTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD de los catálogos del SuperAdmin: recintos, tipos de zona y métodos de pago.
 * Borrar solo es posible si nada lo usa; si ya está en uso, se desactiva en su lugar.
 */
@Service
@RequiredArgsConstructor
public class CatalogService {
    static final String IN_USE = "No se puede eliminar porque ya está en uso. Desactívalo en su lugar.";

    private final VenueRepository venues;
    private final ZoneTypeRepository zoneTypes;
    private final PaymentMethodRepository paymentMethods;

    // ---------- Recintos ----------
    @Transactional(readOnly = true)
    public PageResponse<VenueDto> venues(String q, Boolean active, int page, int size) {
        return PageResponse.of(venues.search(Search.like(q), active,
                Search.page(page, size, Sort.by("name").and(Sort.by("city")))), VenueDto::of);
    }

    @Transactional(readOnly = true)
    public VenueDto venue(Long id) {
        return VenueDto.of(find(venues, id, "Recinto"));
    }

    @Transactional
    public VenueDto createVenue(VenueRequest r) {
        if (venues.existsByNameIgnoreCaseAndCityIgnoreCase(r.name().trim(), r.city().trim())) {
            throw new FieldException("name", "Ya existe un recinto con ese nombre en esa ciudad.");
        }
        Venue v = new Venue();
        apply(v, r);
        return VenueDto.of(save(venues, v));
    }

    @Transactional
    public VenueDto updateVenue(Long id, VenueRequest r) {
        Venue v = find(venues, id, "Recinto");
        if (venues.existsByNameIgnoreCaseAndCityIgnoreCaseAndIdNot(r.name().trim(), r.city().trim(), id)) {
            throw new FieldException("name", "Ya existe un recinto con ese nombre en esa ciudad.");
        }
        apply(v, r);
        return VenueDto.of(save(venues, v));
    }

    @Transactional
    public VenueDto setVenueActive(Long id, boolean active) {
        Venue v = find(venues, id, "Recinto");
        v.setActive(active);
        return VenueDto.of(v);
    }

    @Transactional
    public void deleteVenue(Long id) {
        delete(venues, find(venues, id, "Recinto"));
    }

    private static void apply(Venue v, VenueRequest r) {
        v.setName(r.name().trim());
        v.setAddress(r.address().trim());
        v.setCity(r.city().trim());
        v.setState(r.state().trim());
        v.setMaxCapacity(r.maxCapacity());
    }

    // ---------- Tipos de zona ----------
    @Transactional(readOnly = true)
    public PageResponse<ZoneTypeDto> zoneTypes(String q, Boolean active, int page, int size) {
        return PageResponse.of(zoneTypes.search(Search.like(q), active,
                Search.page(page, size, Sort.by("sortOrder").and(Sort.by("name")))), ZoneTypeDto::of);
    }

    @Transactional(readOnly = true)
    public ZoneTypeDto zoneType(Long id) {
        return ZoneTypeDto.of(find(zoneTypes, id, "Tipo de zona"));
    }

    @Transactional
    public ZoneTypeDto createZoneType(ZoneTypeRequest r) {
        if (zoneTypes.existsByNameIgnoreCase(r.name().trim())) {
            throw new FieldException("name", "Ya existe un tipo de zona con ese nombre.");
        }
        ZoneType z = new ZoneType();
        apply(z, r);
        return ZoneTypeDto.of(save(zoneTypes, z));
    }

    @Transactional
    public ZoneTypeDto updateZoneType(Long id, ZoneTypeRequest r) {
        ZoneType z = find(zoneTypes, id, "Tipo de zona");
        if (zoneTypes.existsByNameIgnoreCaseAndIdNot(r.name().trim(), id)) {
            throw new FieldException("name", "Ya existe un tipo de zona con ese nombre.");
        }
        apply(z, r);
        return ZoneTypeDto.of(save(zoneTypes, z));
    }

    @Transactional
    public ZoneTypeDto setZoneTypeActive(Long id, boolean active) {
        ZoneType z = find(zoneTypes, id, "Tipo de zona");
        z.setActive(active);
        return ZoneTypeDto.of(z);
    }

    @Transactional
    public void deleteZoneType(Long id) {
        delete(zoneTypes, find(zoneTypes, id, "Tipo de zona"));
    }

    private static void apply(ZoneType z, ZoneTypeRequest r) {
        z.setName(r.name().trim());
        z.setDescription(blankToNull(r.description()));
        z.setSortOrder(r.sortOrder());
    }

    // ---------- Métodos de pago ----------
    @Transactional(readOnly = true)
    public PageResponse<PaymentMethodDto> paymentMethods(String q, Boolean active, int page, int size) {
        return PageResponse.of(paymentMethods.search(Search.like(q), active,
                Search.page(page, size, Sort.by("name"))), PaymentMethodDto::of);
    }

    @Transactional(readOnly = true)
    public PaymentMethodDto paymentMethod(Long id) {
        return PaymentMethodDto.of(find(paymentMethods, id, "Método de pago"));
    }

    @Transactional
    public PaymentMethodDto createPaymentMethod(PaymentMethodRequest r) {
        if (r.code() == null || r.code().isBlank()) {
            throw new FieldException("code", "Escribe el código");
        }
        if (paymentMethods.existsByCodeIgnoreCase(r.code())) {
            throw new FieldException("code", "Ya existe un método de pago con ese código.");
        }
        if (paymentMethods.existsByNameIgnoreCase(r.name().trim())) {
            throw new FieldException("name", "Ya existe un método de pago con ese nombre.");
        }
        PaymentMethod p = new PaymentMethod();
        p.setCode(r.code());
        p.setName(r.name().trim());
        p.setDescription(blankToNull(r.description()));
        return PaymentMethodDto.of(save(paymentMethods, p));
    }

    /** Actualiza nombre y descripción; el código se ignora porque no se puede cambiar. */
    @Transactional
    public PaymentMethodDto updatePaymentMethod(Long id, PaymentMethodRequest r) {
        PaymentMethod p = find(paymentMethods, id, "Método de pago");
        if (paymentMethods.existsByNameIgnoreCaseAndIdNot(r.name().trim(), id)) {
            throw new FieldException("name", "Ya existe un método de pago con ese nombre.");
        }
        p.setName(r.name().trim());
        p.setDescription(blankToNull(r.description()));
        return PaymentMethodDto.of(save(paymentMethods, p));
    }

    @Transactional
    public PaymentMethodDto setPaymentMethodActive(Long id, boolean active) {
        PaymentMethod p = find(paymentMethods, id, "Método de pago");
        p.setActive(active);
        return PaymentMethodDto.of(p);
    }

    @Transactional
    public void deletePaymentMethod(Long id) {
        delete(paymentMethods, find(paymentMethods, id, "Método de pago"));
    }

    // ---------- Comunes ----------
    private static <E> E find(JpaRepository<E, Long> repo, Long id, String what) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound(what + " no encontrado."));
    }

    /** Guarda y traduce choques de unicidad simultáneos a 409. */
    private static <E> E save(JpaRepository<E, Long> repo, E e) {
        try {
            return repo.saveAndFlush(e);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("Ya existe un registro con esos datos.");
        }
    }

    /** Borra; si otra tabla lo referencia (llave foránea), responde 409 con sugerencia. */
    private static <E> void delete(JpaRepository<E, Long> repo, E e) {
        try {
            repo.delete(e);
            repo.flush();
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict(IN_USE);
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
