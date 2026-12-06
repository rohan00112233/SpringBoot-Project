package com.sentinelledger.controller;

import java.security.Principal;
import org.springframework.web.bind.annotation.*;
import com.sentinelledger.dto.*;
import com.sentinelledger.service.CustomerService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {
    private final CustomerService customers;
    public CustomerController(CustomerService customers) { this.customers=customers; }

    @GetMapping("/me")
    public CustomerDashboardResponse me(Principal principal) { return customers.dashboard(principal.getName()); }

    @PostMapping("/transfers")
    public TransactionResponse transfer(Principal principal, @Valid @RequestBody CustomerTransferRequest request) {
        return customers.transfer(principal.getName(), request);
    }
}
