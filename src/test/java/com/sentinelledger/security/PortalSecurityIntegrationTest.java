package com.sentinelledger.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.sentinelledger.entity.*;
import com.sentinelledger.repository.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortalSecurityIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    private Account customerAccount;

    @BeforeEach
    void setup() {
        users.deleteAll();
        accounts.deleteAll();
        customerAccount=accounts.saveAndFlush(new Account("Test Customer","SEC10001",new BigDecimal("2500.00")));
        accounts.saveAndFlush(new Account("Other Customer","SEC10002",new BigDecimal("500.00")));
        users.saveAndFlush(new AppUser("customer@example.com",encoder.encode("StrongPassword123"),AppRole.CUSTOMER,customerAccount));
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
}
