package com.sentinelledger.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.sentinelledger.dto.*;
import com.sentinelledger.service.AdminService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;
    public AdminController(AdminService admin) { this.admin=admin; }

    @PostMapping("/accounts/{accountId}/invitation")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationResponse invite(@PathVariable Long accountId) { return admin.invite(accountId); }

    @GetMapping("/customers")
    public List<CustomerAccountResponse> customers() { return admin.customers(); }

    @GetMapping("/fraud-alerts")
    public List<FraudAlertResponse> alerts() { return admin.fraudAlerts(); }

    @PostMapping("/fraud-alerts/{id}/review")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void review(@PathVariable Long id) { admin.reviewAlert(id); }
}
