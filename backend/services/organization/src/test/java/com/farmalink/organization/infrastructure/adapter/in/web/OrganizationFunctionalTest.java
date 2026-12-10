package com.farmalink.organization.infrastructure.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrganizationSessionController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrganizationFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void pharmacySessionReturnsPharmacyModules() throws Exception {
        mockMvc.perform(post("/api/v1/organizations/auth/session")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "username": "farmacia.test",
                      "role": "PHARMACY",
                      "tenantId": "TENANT-01"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("PHARMACY"))
            .andExpect(jsonPath("$.tenantId").value("TENANT-01"))
            .andExpect(jsonPath("$.allowedModules").isArray())
            .andExpect(jsonPath("$.allowedModules").value(
                org.hamcrest.Matchers.hasItems(
                    "dashboard", "consumption", "campaigns"
                )
            ));
    }

    @Test
    void adminSessionReturnsAdministrationModules() throws Exception {
        mockMvc.perform(post("/api/v1/organizations/auth/session")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "username": "admin.test",
                      "role": "ADMIN",
                      "tenantId": "TENANT-02"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.allowedModules").value(
                org.hamcrest.Matchers.hasItems(
                    "dashboard", "agreements", "campaigns", "identity-ad"
                )
            ));
    }

    @Test
    void companySessionReturnsCompanyContext() throws Exception {
        mockMvc.perform(post("/api/v1/organizations/auth/session")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "username": "company.test",
                      "role": "COMPANY",
                      "tenantId": "TENANT-03"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("COMPANY"))
            .andExpect(jsonPath("$.allowedModules").value(
                org.hamcrest.Matchers.hasItems(
                    "dashboard", "employees-quota", "consumption", "campaigns"
                )
            ));
    }

    @Test
    void blankUsernameReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/organizations/auth/session")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "username": " ",
                      "role": "PHARMACY",
                      "tenantId": "TENANT-01"
                    }
                    """))
            .andExpect(status().isBadRequest());
    }
}