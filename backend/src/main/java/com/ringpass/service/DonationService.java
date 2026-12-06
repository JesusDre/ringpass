package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.dto.DonationDtos.*;
import com.ringpass.model.*;
import com.ringpass.repository.*;
import com.ringpass.ringmatch.RmBout;
import com.ringpass.ringmatch.RmBoutRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Donaciones a peleadores (RF-32 a RF-36, RN-08 a RN-11). */
@Service
@RequiredArgsConstructor
public class DonationService {
    static final Set<SalesStatus> DONATABLE = EnumSet.of(SalesStatus.ON_SALE, SalesStatus.PAUSED, SalesStatus.CLOSED);

    private final DonationRepository donations;
    private final PayoutRepository payouts;
    private final EventSalesRepository sales;
    private final RmEventRepository rmEvents;
    private final RmBoutRepository rmBouts;
    private final UserRepository users;
    private final FeeService fees;
    private final PaymentService paymentService;
    private final Clock clock;

    @Transactional
    public DonationDto donate(Long userId, DonationRequest r) {
        EventSales s = sales.findByEventId(r.eventId())
                .filter(x -> DONATABLE.contains(x.getSalesStatus()))
                .orElseThrow(() -> new FieldException("eventId", "Este evento no recibe donaciones."));
        RmEvent e = rmEvents.findById(r.eventId()).orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
        if (RmEvent.CANCELLED.equals(e.getStatus())) throw ApiException.conflict("El evento se canceló.");
        if (LocalDateTime.now(clock).isAfter(e.getEventDate().plusHours(24))) {
            throw ApiException.conflict("Las donaciones para este evento ya cerraron.");
        }
        RmBout bout = rmBouts.card(r.eventId()).stream()
                .filter(b -> b.getRedCorner().getId().equals(r.boxerId()) || b.getBlueCorner().getId().equals(r.boxerId()))
                .findFirst()
                .orElseThrow(() -> new FieldException("boxerId", "Ese peleador no está en la cartelera de este evento."));
        String boxerName = bout.getRedCorner().getId().equals(r.boxerId())
                ? bout.getRedCorner().getFullName() : bout.getBlueCorner().getFullName();

        FeeConfig fee = fees.currentConfig();
        BigDecimal amount = FeeCalculator.money(r.amount());
        BigDecimal platformFee = FeeCalculator.donationFee(amount, fee.getDonationFeePercent());
        Payment p = paymentService.charge(userId, r.paymentMethod(), r.card(), amount, r.idempotencyKey(),
                "RingPass donación para " + boxerName);

        Donation d = new Donation();
        d.setUser(users.getReferenceById(userId));
        d.setBoxerId(r.boxerId());
        d.setBoxerName(boxerName);
        d.setEventId(r.eventId());
        d.setEventSales(s);
        d.setAmount(amount);
        d.setPlatformFee(platformFee);
        d.setNetAmount(amount.subtract(platformFee));
        d.setFeeConfig(fee);
        d.setMessage(r.message() == null || r.message().isBlank() ? null : r.message().trim());
        d.setAnonymous(r.anonymous());
        d.setPayment(p);
        donations.save(d);
        return view(d);
    }

    @Transactional(readOnly = true)
    public EventDonations forEvent(Long eventId) {
        Set<Long> onCard = new HashSet<>();
        rmBouts.card(eventId).forEach(b -> { onCard.add(b.getRedCorner().getId()); onCard.add(b.getBlueCorner().getId()); });
        List<FighterTotal> totals = donations.summaryByEvent(eventId).stream()
                .map(r -> new FighterTotal((Long) r[0], (String) r[3], (BigDecimal) r[1], ((Number) r[2]).longValue(),
                        onCard.contains((Long) r[0]))).toList();
        List<PublicMessage> msgs = donations.recentWithMessage(eventId, PageRequest.of(0, 8)).stream()
                .map(d -> new PublicMessage(publicName(d), d.getBoxerName(), d.getAmount(), d.getMessage(), d.getCreatedAt()))
                .toList();
        return new EventDonations(totals, msgs);
    }

    @Transactional(readOnly = true)
    public List<DonationDto> mine(Long userId) {
        return donations.findMine(userId).stream().map(DonationService::view).toList();
    }

    // ---------- SuperAdmin ----------
    @Transactional(readOnly = true)
    public List<BoxerBalance> balances() {
        Map<Long, BigDecimal> paid = new HashMap<>();
        payouts.paidByBoxer().forEach(r -> paid.put((Long) r[0], (BigDecimal) r[1]));
        return donations.totalsByBoxer().stream().map(r -> {
            Long id = (Long) r[0];
            BigDecimal net = (BigDecimal) r[4];
            BigDecimal out = paid.getOrDefault(id, BigDecimal.ZERO);
            return new BoxerBalance(id, (String) r[1], ((Number) r[5]).longValue(), (BigDecimal) r[2],
                    (BigDecimal) r[3], net, FeeCalculator.money(out), FeeCalculator.money(net.subtract(out)));
        }).toList();
    }

    @Transactional
    public PayoutDto registerPayout(Long adminId, PayoutRequest r) {
        String name = donations.nameOf(r.boxerId());
        if (name == null) throw new FieldException("boxerId", "Ese peleador no tiene donaciones.");
        BigDecimal pending = donations.netForBoxer(r.boxerId()).subtract(payouts.paidToBoxer(r.boxerId()));
        BigDecimal amount = FeeCalculator.money(r.amount());
        if (amount.compareTo(pending) > 0) {
            throw new FieldException("amount", "El monto supera el saldo pendiente ($" + FeeCalculator.money(pending) + ").");
        }
        Payout p = new Payout();
        p.setBoxerId(r.boxerId());
        p.setBoxerName(name);
        p.setAmount(amount);
        p.setReference(r.reference().trim());
        p.setPaidAt(r.paidAt() == null ? LocalDate.now(clock) : r.paidAt());
        p.setRegisteredBy(users.getReferenceById(adminId));
        payouts.save(p);
        return new PayoutDto(p.getId(), p.getBoxerId(), p.getBoxerName(), p.getAmount(), p.getReference(), p.getPaidAt(),
                users.findById(adminId).map(User::getFullName).orElse(""));
    }

    @Transactional(readOnly = true)
    public List<PayoutDto> payoutHistory() {
        return payouts.history().stream().map(p -> new PayoutDto(p.getId(), p.getBoxerId(), p.getBoxerName(), p.getAmount(),
                p.getReference(), p.getPaidAt(), p.getRegisteredBy().getFullName())).toList();
    }

    /** RN-10: los anónimos se muestran como "Anónimo"; los demás con nombre e inicial del apellido. */
    static String publicName(Donation d) {
        if (d.isAnonymous()) return "Anónimo";
        User u = d.getUser();
        return u.getFirstName() + " " + u.getLastName().charAt(0) + ".";
    }

    static DonationDto view(Donation d) {
        Payment p = d.getPayment();
        return new DonationDto(d.getId(), d.getEventId(), d.getBoxerId(), d.getBoxerName(), d.getAmount(),
                d.getPlatformFee(), d.getNetAmount(), d.getMessage(), d.isAnonymous(), p.getMethod().getName(),
                p.getLast4(), p.getProviderRef(), d.getCreatedAt());
    }
}
