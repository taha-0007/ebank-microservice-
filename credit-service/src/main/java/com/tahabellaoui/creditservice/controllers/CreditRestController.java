package com.tahabellaoui.creditservice.controllers;

import com.tahabellaoui.creditservice.dto.CreateCreditApplicationRequest;
import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.services.CreditApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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
            @RequestHeader("X-Customer-Id") Long customerId,
            @RequestBody CreateCreditApplicationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        return creditApplicationService.create(customerId, request.amount(), request.durationMonths(),
                CreditChannel.ANGULAR);
    }

    @GetMapping("/my")
    public List<CreditApplication> findMy(@RequestHeader("X-Customer-Id") Long customerId) {
        return creditApplicationService.findMy(customerId);
    }

    @GetMapping("/{id}")
    public CreditApplication findById(@PathVariable Long id,
                                      @RequestHeader("X-Customer-Id") Long customerId) {
        return creditApplicationService.findById(id, customerId);
    }
}
