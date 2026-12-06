package com.sentinelledger.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.sentinelledger.entity.*;
import com.sentinelledger.repository.*;
import com.sentinelledger.service.AdminService;
import com.sentinelledger.service.AuthService;
import com.sentinelledger.dto.CustomerRegistrationRequest;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortalSecurityIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired AdminService adminService;
    @Autowired AuthService authService;
    @Autowired CustomerInvitationRepository invitations;
    @Autowired LedgerEntryRepository ledgerEntries;
    @Autowired TransactionRepository transactions;
    @Autowired FraudAlertRepository fraudAlerts;
    private Account customerAccount;
    private Account otherAccount;

    @BeforeEach
    void setup() {
        ledgerEntries.deleteAll();
        transactions.deleteAll();
        fraudAlerts.deleteAll();
        invitations.deleteAll();
        users.deleteAll();
        accounts.deleteAll();
        customerAccount=accounts.saveAndFlush(new Account("Test Customer","SEC10001",new BigDecimal("2500.00")));
        otherAccount=accounts.saveAndFlush(new Account("Other Customer","SEC10002",new BigDecimal("500.00")));
        users.saveAndFlush(new AppUser("customer@example.com",encoder.encode("StrongPassword123"),AppRole.CUSTOMER,customerAccount));
        users.saveAndFlush(new AppUser("admin@example.com",encoder.encode("AdminPassword12345"),AppRole.ADMIN,null));
    }

    @Test
    void anonymousUserCannotReadAccounts() throws Exception {
        mvc.perform(get("/api/accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles="CUSTOMER")
    void customerCannotAccessAdminAccountApi() throws Exception {
        mvc.perform(get("/api/accounts")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles="ADMIN")
    void adminCanReadAccounts() throws Exception {
        mvc.perform(get("/api/accounts")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @WithMockUser(roles="ADMIN")
    void linkedCustomerAccountCannotBeDeleted() throws Exception {
        mvc.perform(delete("/api/accounts/" + customerAccount.getId()).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "This record is linked to other data and cannot be changed or deleted."));
        org.junit.jupiter.api.Assertions.assertTrue(accounts.existsById(customerAccount.getId()));
    }

    @Test
    @WithMockUser(username="customer@example.com",roles="CUSTOMER")
    void customerCanReadOnlyTheirOwnDashboard() throws Exception {
        mvc.perform(get("/api/customer/me")).andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(customerAccount.getId()))
                .andExpect(jsonPath("$.accountNumber").value("SEC10001"))
                .andExpect(jsonPath("$.balance").value(2500.0))
                .andExpect(jsonPath("$.transactions").isArray());
    }

    @Test
    @WithMockUser(roles="CUSTOMER")
    void customerCannotAccessAdminEndpoints() throws Exception {
        mvc.perform(get("/api/admin/customers")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username="customer@example.com",roles="CUSTOMER")
    void customerTransferUsesTheAuthenticatedCustomerAccount() throws Exception {
        mvc.perform(post("/api/customer/transfers").with(csrf())
                .contentType("application/json")
                .content("{\"receiverAccountNumber\":\"SEC10002\",\"amount\":100.00}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.senderAccountId").value(customerAccount.getId()))
            .andExpect(jsonPath("$.receiverAccountId").value(otherAccount.getId()));
    }

    @Test
    void registrationRequiresAnAdminIssuedSingleUseInvitation() {
        var invitation=adminService.invite(otherAccount.getId());
        authService.register(new CustomerRegistrationRequest(
                "new.customer@example.com","VeryStrongPassword123",invitation.activationCode()));
        org.junit.jupiter.api.Assertions.assertTrue(users.existsByUsernameIgnoreCase("new.customer@example.com"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> authService.register(new CustomerRegistrationRequest(
                        "second.email@example.com","VeryStrongPassword123",invitation.activationCode())));
    }

    @Test
    void registrationRejectsPasswordsThatExceedBcryptUtf8Limit() {
        String overLimit = "🔐".repeat(19);
        org.junit.jupiter.api.Assertions.assertTrue(overLimit.length() <= 72);
        org.junit.jupiter.api.Assertions.assertTrue(overLimit.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> authService.register(new CustomerRegistrationRequest(
                        "utf8.password@example.com", overLimit, "not-a-valid-code")));
    }

    @Test
    void customerLoginRedirectsToCustomerPortal() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                .param("username","customer@example.com")
                .param("password","StrongPassword123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location","/customer/dashboard"));
    }

    @Test
    void adminLoginRedirectsToAdminPortal() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                .param("username","admin@example.com")
                .param("password","AdminPassword12345"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location","/admin/dashboard"));
    }

    @Test
    void anonymousCustomerPageRedirectsToCustomerLogin() throws Exception {
        mvc.perform(get("/customer/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location","/customer/login"));
    }

    @Test
    void anonymousAdminPageRedirectsToAdminLogin() throws Exception {
        mvc.perform(get("/admin/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location","/admin/login"));
    }

    @Test
    @WithMockUser(roles="ADMIN")
    void adminDashboardRendersTheExistingManagementInterface() throws Exception {
        mvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    @WithMockUser(username="customer@example.com",roles="CUSTOMER")
    void customerDashboardRendersCustomerTransferInterface() throws Exception {
        mvc.perform(get("/customer/dashboard"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/customer-dashboard.html"));
    }

    @Test
    @WithMockUser(roles="CUSTOMER")
    void customerCannotOpenTheAdminDashboardStaticResourceDirectly() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles="ADMIN")
    void adminStaticDashboardContainsManagementSections() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Customer Management")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Fraud Alerts")));
    }

    @Test
    @WithMockUser(username="customer@example.com",roles="CUSTOMER")
    void customerStaticDashboardContainsTransferAndHistorySections() throws Exception {
        mvc.perform(get("/customer-dashboard.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Transfer money")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("My transaction history")));
    }

    @Test
    void csrfEndpointReturnsTheHeaderNameAndTokenUsedByBrowserPortals() throws Exception {
        mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").isNotEmpty());
    }


    @Test
    void browserCsrfTokenCanAuthenticateTheLoginPost() throws Exception {
        var csrfResult = mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        String body = csrfResult.getResponse().getContentAsString();
        String headerName = body.split("\\"headerName\\":\\"")[1].split("\\"")[0];
        String token = body.split("\\"token\\":\\"")[1].split("\\"")[0];
        var session = (org.springframework.mock.web.MockHttpSession) csrfResult.getRequest().getSession(false);
        mvc.perform(post("/api/auth/login")
                .session(session)
                .header(headerName, token)
                .param("username", "customer@example.com")
                .param("password", "StrongPassword123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", "/customer/dashboard"));
    }

}
