package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.common.PageResponse;
import com.ringpass.common.Search;
import com.ringpass.dto.UserAdminDtos.AccountDto;
import com.ringpass.dto.UserAdminDtos.NewAccountRequest;
import com.ringpass.dto.UserAdminDtos.NewAccountResponse;
import com.ringpass.model.Role;
import com.ringpass.model.User;
import com.ringpass.repository.UserRepository;
import com.ringpass.security.TemporaryPassword;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Cuentas administradas: el SuperAdmin ve a todos y crea organizadores; cada organizador
 * crea y administra solo a sus taquilleros.
 */
@Service
@RequiredArgsConstructor
public class AccountService {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    // ---------- SuperAdmin ----------
    @Transactional(readOnly = true)
    public PageResponse<AccountDto> search(String q, Role role, Boolean active, int page, int size) {
        return PageResponse.of(users.search(Search.like(q), role, active, null,
                Search.page(page, size, Sort.by("createdAt").descending())), AccountDto::of);
    }

    @Transactional
    public NewAccountResponse createOrganizer(NewAccountRequest r) {
        return create(r, Role.ORGANIZER, null);
    }

    /** Activa o desactiva cualquier cuenta, salvo la propia (para no quedarse sin acceso). */
    @Transactional
    public AccountDto setActive(Long id, boolean active, Long adminId) {
        if (id.equals(adminId)) {
            throw ApiException.conflict("No puedes desactivar tu propia cuenta.");
        }
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Usuario no encontrado."));
        u.setActive(active);
        return AccountDto.of(u);
    }

    // ---------- Organizador ----------
    @Transactional(readOnly = true)
    public PageResponse<AccountDto> myStaff(Long organizerId, String q, Boolean active, int page, int size) {
        return PageResponse.of(users.search(Search.like(q), Role.STAFF, active, organizerId,
                Search.page(page, size, Sort.by("firstName").and(Sort.by("lastName")))), AccountDto::of);
    }

    @Transactional
    public NewAccountResponse createStaff(Long organizerId, NewAccountRequest r) {
        return create(r, Role.STAFF, users.getReferenceById(organizerId));
    }

    /** Un organizador solo puede tocar a SUS taquilleros; los ajenos responden 404 (no se revela que existen). */
    @Transactional
    public AccountDto setStaffActive(Long organizerId, Long staffId, boolean active) {
        User u = users.findByIdAndOrganizerId(staffId, organizerId)
                .filter(x -> x.getRole() == Role.STAFF)
                .orElseThrow(() -> ApiException.notFound("Taquillero no encontrado."));
        u.setActive(active);
        return AccountDto.of(u);
    }

    // ---------- Común ----------
    private NewAccountResponse create(NewAccountRequest r, Role role, User organizer) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new FieldException("email", "Ya existe una cuenta con ese correo.");
        }
        String temporary = TemporaryPassword.generate();
        User u = new User();
        u.setEmail(email);
        u.setFirstName(r.firstName().trim());
        u.setLastName(r.lastName().trim());
        u.setPhone(r.phone().trim());
        u.setRole(role);
        u.setOrganizer(organizer);
        u.setPasswordHash(encoder.encode(temporary));
        u.setMustChangePassword(true);
        try {
            users.saveAndFlush(u);
        } catch (DataIntegrityViolationException e) {
            throw new FieldException("email", "Ya existe una cuenta con ese correo.");
        }
        return new NewAccountResponse(AccountDto.of(u), temporary);
    }
}
