package com.tahabellaoui.creditservice.controllers;

import com.tahabellaoui.creditservice.dto.CreditDashboard;
import com.tahabellaoui.creditservice.dto.DecisionRequest;
import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.services.CreditApplicationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/advisor")
@PreAuthorize("hasRole('ADVISOR')")
public class AdvisorRestController {

    private final CreditApplicationService creditApplicationService;

    public AdvisorRestController(CreditApplicationService creditApplicationService) {
        this.creditApplicationService = creditApplicationService;
    }

    @GetMapping("/applications")
    public List<CreditApplication> findAll() {
        return creditApplicationService.findAll();
    }

    @PostMapping("/applications/{id}/decide")
    public CreditApplication decide(@PathVariable Long id, @RequestBody DecisionRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return creditApplicationService.decide(id, request.status(), request.rejectionReason(),
                jwt.getClaimAsString("preferred_username"));
    }

    @GetMapping("/dashboard")
    public CreditDashboard dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditApplicationService.dashboard(from, to);
    }
}
