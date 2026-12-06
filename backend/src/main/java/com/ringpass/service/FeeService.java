package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.dto.FeeDtos.FeeConfigDto;
import com.ringpass.dto.FeeDtos.FeeConfigRequest;
import com.ringpass.dto.FeeDtos.FeesOverview;
import com.ringpass.dto.FeeDtos.Status;
import com.ringpass.model.FeeConfig;
import com.ringpass.repository.FeeConfigRepository;
import com.ringpass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Cargos por servicio con historial. Una configuración nunca se edita: se programa otra con su
 * fecha de inicio. Solo las programadas (que aún no empiezan) se pueden borrar.
 */
@Service
@RequiredArgsConstructor
public class FeeService {
    private final FeeConfigRepository fees;
    private final UserRepository users;
    private final Clock clock;

    /** Configuración vigente ahora. La usarán el checkout (#17) y las donaciones (#20). */
    @Transactional(readOnly = true)
    public FeeConfig currentConfig() {
        return fees.findFirstByValidFromLessThanEqualOrderByValidFromDesc(now())
                .orElseThrow(() -> new IllegalStateException("No hay configuración de cargos vigente"));
    }

    @Transactional(readOnly = true)
    public FeesOverview overview() {
        FeeConfig current = currentConfig();
        LocalDateTime now = now();
        List<FeeConfigDto> history = fees.findAllByOrderByValidFromDesc().stream()
                .map(f -> FeeConfigDto.of(f, statusOf(f, current, now)))
                .toList();
        return new FeesOverview(FeeConfigDto.of(current, Status.CURRENT), history);
    }

    @Transactional
    public FeeConfigDto create(FeeConfigRequest r, Long adminId) {
        LocalDateTime now = now();
        // Sin fracciones de segundo: la base redondea a microsegundos y podría guardar una hora
        // posterior a "ahora", con lo que la configuración no quedaría vigente al instante.
        LocalDateTime from = r.validFrom() == null
                ? now.truncatedTo(ChronoUnit.SECONDS)
                : r.validFrom().truncatedTo(ChronoUnit.MINUTES);
        // Un minuto de tolerancia por el tiempo que tarda el formulario en enviarse.
        if (from.isBefore(now.minusMinutes(1))) {
            throw new FieldException("validFrom", "La fecha de inicio no puede estar en el pasado.");
        }
        if (fees.existsByValidFrom(from)) {
            throw new FieldException("validFrom", "Ya hay una configuración que empieza en ese momento.");
        }
        FeeConfig f = new FeeConfig();
        f.setTicketFeePercent(FeeCalculator.money(r.ticketFeePercent()));
        f.setTicketFeeFixed(FeeCalculator.money(r.ticketFeeFixed()));
        f.setDonationFeePercent(FeeCalculator.money(r.donationFeePercent()));
        f.setValidFrom(from);
        f.setNote(r.note() == null || r.note().isBlank() ? null : r.note().trim());
        f.setCreatedBy(users.getReferenceById(adminId));
        try {
            fees.saveAndFlush(f);
        } catch (DataIntegrityViolationException e) {
            throw new FieldException("validFrom", "Ya hay una configuración que empieza en ese momento.");
        }
        return FeeConfigDto.of(f, from.isAfter(now) ? Status.SCHEDULED : Status.CURRENT);
    }

    @Transactional
    public void deleteScheduled(Long id) {
        FeeConfig f = fees.findById(id).orElseThrow(() -> ApiException.notFound("Configuración no encontrada."));
        if (!f.getValidFrom().isAfter(now())) {
            throw ApiException.conflict("Solo se pueden eliminar configuraciones programadas que aún no empiezan.");
        }
        fees.delete(f);
    }

    private static Status statusOf(FeeConfig f, FeeConfig current, LocalDateTime now) {
        if (f.getId().equals(current.getId())) return Status.CURRENT;
        return f.getValidFrom().isAfter(now) ? Status.SCHEDULED : Status.PAST;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
