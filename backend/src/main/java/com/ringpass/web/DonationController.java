package com.ringpass.web;

import com.ringpass.dto.DonationDtos.DonationDto;
import com.ringpass.dto.DonationDtos.DonationRequest;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.service.DonationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Donaciones del aficionado en sesión. */
@RestController
@RequestMapping("/api/donations")
@PreAuthorize(Roles.FAN)
@RequiredArgsConstructor
public class DonationController {
    private final DonationService donations;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DonationDto donate(@Valid @RequestBody DonationRequest r) {
        return donations.donate(CurrentUser.get().id(), r);
    }

    @GetMapping("/mine")
    public List<DonationDto> mine() { return donations.mine(CurrentUser.get().id()); }
}
