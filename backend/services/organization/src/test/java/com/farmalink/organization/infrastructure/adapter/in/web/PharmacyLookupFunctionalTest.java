package com.farmalink.organization.infrastructure.adapter.in.web;

import com.farmalink.organization.domain.model.Pharmacy;
import com.farmalink.organization.domain.port.in.GetPharmacyByIdUseCase;
import com.farmalink.organization.infrastructure.adapter.out.persistence.CompanyRepository;
import com.farmalink.organization.infrastructure.adapter.out.persistence.PharmacyRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrganizationDirectoryController.class)
@AutoConfigureMockMvc(addFilters = false)
class PharmacyLookupFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CompanyRepository companyRepository;

    @MockBean
    private PharmacyRepository pharmacyRepository;

    @MockBean
    private GetPharmacyByIdUseCase getPharmacyByIdUseCase;

    @Test
    void getPharmacyByIdReturnsOkWhenExists() throws Exception {
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222201");
        when(getPharmacyByIdUseCase.getPharmacyById(id)).thenReturn(
                Optional.of(new Pharmacy(id, "1799988877001", "Boticas Central S.A.", "Boticas Central", true))
        );

        mockMvc.perform(get("/api/v1/organizations/pharmacies/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.taxId").value("1799988877001"))
                .andExpect(jsonPath("$.legalName").value("Boticas Central S.A."))
                .andExpect(jsonPath("$.tradeName").value("Boticas Central"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void getPharmacyByIdReturnsNotFoundWhenMissing() throws Exception {
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222299");
        when(getPharmacyByIdUseCase.getPharmacyById(id)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/organizations/pharmacies/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void getPharmacyByIdReturnsBadRequestOnInvalidUuid() throws Exception {
        mockMvc.perform(get("/api/v1/organizations/pharmacies/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }
}