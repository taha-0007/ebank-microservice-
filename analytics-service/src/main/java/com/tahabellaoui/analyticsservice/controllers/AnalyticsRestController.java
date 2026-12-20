package com.tahabellaoui.analyticsservice.controllers;

import com.tahabellaoui.analyticsservice.models.AccountStats;
import com.tahabellaoui.analyticsservice.services.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasRole('ADVISOR')")
public class AnalyticsRestController {

    private final AnalyticsService analyticsService;

    public AnalyticsRestController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/stats")
    public List<AccountStats> getAllStats() {
        return analyticsService.getAllStats();
    }

    @GetMapping("/stats/{accountId}")
    public AccountStats getStats(@PathVariable String accountId) {
        return analyticsService.getStats(accountId);
    }
}
