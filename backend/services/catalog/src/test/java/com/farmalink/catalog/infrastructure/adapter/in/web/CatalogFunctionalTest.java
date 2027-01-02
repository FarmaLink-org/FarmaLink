package com.farmalink.catalog.infrastructure.adapter.in.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** API completa con seguridad y base H2: cubre filtros, roles y aislamiento por farmacia. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void insertProducts() {
        insert("PR-1", "PHA-1", "MED-1", "Paracetamol");
        insert("PR-2", "PHA-2", "MED-1", "Ibuprofeno");
    }

    @Test
    void healthRequiresNoRole() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/health").with(caller("COMPANY", "COM-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void anonymousCallerIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pharmacySeesOnlyItsOwnProducts() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/products").param("q", "para").with(caller("PHARMACY", "PHA-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value("PR-1"));
        mockMvc.perform(get("/api/v1/catalog/products").param("pharmacyId", "PHA-2")
                        .with(caller("PHARMACY", "PHA-1")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/catalog/products/PR-2").with(caller("PHARMACY", "PHA-1")))
                .andExpect(status().isNotFound());
    }

    @Test
    void companyCannotReadTheCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/products").with(caller("COMPANY", "COM-1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void pharmacyUpdatesItsInventory() throws Exception {
        mockMvc.perform(put("/api/v1/catalog/products/PR-1").with(caller("PHARMACY", "PHA-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\": 3.25, \"stock\": 7, \"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(3.25))
                .andExpect(jsonPath("$.stock").value(7))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void invalidUpdateReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/catalog/products/PR-1").with(caller("PHARMACY", "PHA-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\": 0, \"stock\": 7, \"active\": true}"))
                .andExpect(status().isBadRequest());
    }

    private static RequestPostProcessor caller(String role, String organizationId) {
        return jwt().jwt(token -> token.claim("organizationId", organizationId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void insert(String id, String pharmacyId, String sku, String name) {
        entityManager.createNativeQuery(
                        "INSERT INTO product (id, pharmacy_id, sku, name, category, price, stock, "
                                + "requires_prescription, active) VALUES (?1, ?2, ?3, ?4, 'Analgésicos', 2.80, 10, FALSE, TRUE)")
                .setParameter(1, id)
                .setParameter(2, pharmacyId)
                .setParameter(3, sku)
                .setParameter(4, name)
                .executeUpdate();
    }
}
