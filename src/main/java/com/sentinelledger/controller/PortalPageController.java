package com.sentinelledger.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PortalPageController {
    @GetMapping("/")
    public String home() { return "redirect:/admin/login"; }

    @GetMapping("/admin/login")
    public String adminLogin() { return "forward:/admin-login.html"; }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() { return "forward:/index.html"; }

    @GetMapping("/customer/login")
    public String customerLogin() { return "forward:/customer-login.html"; }

    @GetMapping("/customer/register")
    public String customerRegister() { return "forward:/customer-register.html"; }

    @GetMapping("/customer/dashboard")
    public String customerDashboard() { return "forward:/customer-dashboard.html"; }
}
