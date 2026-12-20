package com.tahabellaoui.creditservice.controllers;

import com.tahabellaoui.creditservice.dto.CreateCreditApplicationRequest;
import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.services.CreditApplicationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/credit-applications")
public class CreditRestController {

    private final CreditApplicationService creditApplicationService;

    public CreditRestController(CreditApplicationService creditApplicationService) {
        this.creditApplicationService = creditApplicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditApplication create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateCreditApplicationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        return creditApplicationService.create(customerId(jwt), request.amount(), request.durationMonths(),
                CreditChannel.ANGULAR);
    }

    @GetMapping("/my")
    public List<CreditApplication> findMy(@AuthenticationPrincipal Jwt jwt) {
        return creditApplicationService.findMy(customerId(jwt));
    }

    @GetMapping("/{id}")
    public CreditApplication findById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return creditApplicationService.findById(id, customerId(jwt));
    }

    private Long customerId(Jwt jwt) {
        String customerId = jwt.getClaimAsString("customerId");
        if (customerId == null || customerId.isBlank()) {
            customerId = jwt.getSubject();
        }
        try {
            return Long.valueOf(customerId);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "JWT customerId (or subject fallback) must be a numeric customer id");
        }
    }
}
