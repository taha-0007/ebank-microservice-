package com.tahabellaoui.creditservice.controllers;

import com.tahabellaoui.creditservice.dto.TelegramBindCodeResponse;
import com.tahabellaoui.creditservice.services.TelegramBindCodeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/telegram")
@PreAuthorize("hasRole('CLIENT')")
public class TelegramBindingController {

    private final TelegramBindCodeService bindCodeService;

    public TelegramBindingController(TelegramBindCodeService bindCodeService) {
        this.bindCodeService = bindCodeService;
    }

    @PostMapping("/bind-code")
    public TelegramBindCodeResponse createBindCode(@AuthenticationPrincipal Jwt jwt) {
        String customerId = jwt.getClaimAsString("customerId");
        if (customerId == null || customerId.isBlank()) {
            customerId = jwt.getSubject();
        }
        try {
            return bindCodeService.createForCustomer(Long.valueOf(customerId));
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "JWT customerId (or subject fallback) must be a numeric customer id");
        }
    }
}
