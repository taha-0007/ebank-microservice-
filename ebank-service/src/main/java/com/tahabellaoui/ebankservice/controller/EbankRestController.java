package com.tahabellaoui.ebankservice.controller;

import com.tahabellaoui.ebankservice.entities.BankAccount;
import com.tahabellaoui.ebankservice.entities.BankOperation;
import com.tahabellaoui.ebankservice.dto.CreateOperationRequest;
import com.tahabellaoui.ebankservice.services.EbankService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class EbankRestController {

    private EbankService ebankService;

    // Constructeur pour l'injection de dépendance
    public EbankRestController(EbankService ebankService) {
        this.ebankService = ebankService;
    }

    // 1. Récupérer tous les comptes (GET)
    @GetMapping("/accounts")
    public List<BankAccount> getAllBankAccounts() {
        return ebankService.getAllBankAccounts();
    }

    // 2. Récupérer un compte par son ID (GET)
    @GetMapping("/accounts/{id}")
    public BankAccount getBankAccountById(@PathVariable String id) {
        return ebankService.getBankAccountById(id);
    }

    // 3. Sauvegarder un nouveau compte (POST)
    @PostMapping("/accounts")
    public BankAccount save(@RequestBody BankAccount bankAccount) {
        // J'ai ajouté "return" ici, car la méthode du service renvoie le compte sauvegardé
        return ebankService.save(bankAccount);
    }

    @PostMapping("/accounts/{accountId}/operations")
    @ResponseStatus(HttpStatus.CREATED)
    public BankOperation recordOperation(@PathVariable String accountId,
                                         @RequestBody CreateOperationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        return ebankService.recordOperation(accountId, request.type(), request.amount());
    }
}