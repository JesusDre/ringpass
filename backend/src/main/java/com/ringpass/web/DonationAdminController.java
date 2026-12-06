package com.ringpass.web;

import com.ringpass.dto.DonationDtos.BoxerBalance;
import com.ringpass.dto.DonationDtos.PayoutDto;
import com.ringpass.dto.DonationDtos.PayoutRequest;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.DonationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Saldos por peleador y liquidaciones. Solo SuperAdmin. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize(Roles.SUPERADMIN)
@RequiredArgsConstructor
public class DonationAdminController {
    private final DonationService donations;

    @GetMapping("/fighters/balances")
    public List<BoxerBalance> balances() { return donations.balances(); }

    @GetMapping("/payouts")
    public List<PayoutDto> payouts() { return donations.payoutHistory(); }

    @PostMapping("/payouts") @ResponseStatus(HttpStatus.CREATED)
    public PayoutDto register(@Valid @RequestBody PayoutRequest r) {
        return donations.registerPayout(CurrentUser.get().id(), r);
    }
}
