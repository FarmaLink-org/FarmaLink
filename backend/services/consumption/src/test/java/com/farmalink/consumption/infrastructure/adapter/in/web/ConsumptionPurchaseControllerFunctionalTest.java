package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.application.service.DuplicatePurchaseException;
import com.farmalink.consumption.application.service.PurchaseNotFoundException;
import com.farmalink.consumption.domain.model.ConsumptionSummary;
import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.GetConsumptionSummaryUseCase;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import com.farmalink.consumption.domain.port.in.ListPurchasesQuery;
import com.farmalink.consumption.domain.port.in.ListPurchasesUseCase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConsumptionPurchaseController.class)
@AutoConfigureMockMvc(addFilters = false)
class ConsumptionPurchaseControllerFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegisterPurchaseUseCase registerPurchaseUseCase;

    @MockBean
    private GetPurchaseUseCase getPurchaseUseCase;

    @MockBean
    private GetConsumptionSummaryUseCase getConsumptionSummaryUseCase;

    @MockBean
    private ListPurchasesUseCase listPurchasesUseCase;

    @Test
    void shouldCreatePurchaseAndReturnCreated() throws Exception {
        PurchaseItem item = new PurchaseItem(1L, "MED-01", "Losartan 50mg", "Cardiologia", 2, new BigDecimal("8.50"));
        Purchase created = new Purchase(
                "PUR-100",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("17.00"),
                Instant.parse("2026-12-12T12:00:00Z"),
                "2026-12",
                PurchaseStatus.PENDING,
                "operador@farmalink.ec",
                null,
                List.of(item)
        );
        when(registerPurchaseUseCase.register(any())).thenReturn(created);

        mockMvc.perform(post("/api/v1/consumption/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "PUR-100",
                                  "companyId": "COMP-01",
                                  "pharmacyId": "PHARM-01",
                                  "branchId": "BR-01",
                                  "employeeId": "EMP-01",
                                  "total": 17.00,
                                  "period": "2026-12",
                                  "items": [
                                    {
                                      "productId": "MED-01",
                                      "name": "Losartan 50mg",
                                      "category": "Cardiologia",
                                      "qty": 2,
                                      "unitPrice": 8.50
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/consumption/purchases/PUR-100"))
                .andExpect(jsonPath("$.id").value("PUR-100"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void shouldReturnPurchaseById() throws Exception {
        PurchaseItem item = new PurchaseItem(1L, "MED-01", "Losartan 50mg", "Cardiologia", 1, new BigDecimal("8.50"));
        Purchase purchase = new Purchase(
                "PUR-100",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("8.50"),
                Instant.parse("2026-12-12T12:00:00Z"),
                "2026-12",
                PurchaseStatus.PENDING,
                null,
                null,
                List.of(item)
        );
        when(getPurchaseUseCase.getById("PUR-100")).thenReturn(purchase);

        mockMvc.perform(get("/api/v1/consumption/purchases/PUR-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("PUR-100"));
    }

    @Test
    void shouldReturnPurchaseSummaryFromReadModel() throws Exception {
        ConsumptionSummary summary = new ConsumptionSummary(
                1L,
                "EMP-01",
                "2026-12",
                new BigDecimal("42.50"),
                Instant.parse("2026-12-12T12:00:00Z")
        );
        when(getConsumptionSummaryUseCase.getSummary("EMP-01", "2026-12")).thenReturn(List.of(summary));

        mockMvc.perform(get("/api/v1/consumption/purchases/summary")
                        .param("employeeId", "EMP-01")
                        .param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeId").value("EMP-01"))
                .andExpect(jsonPath("$[0].period").value("2026-12"))
                .andExpect(jsonPath("$[0].confirmedTotal").value(42.50));
    }

    @Test
    void shouldReturnNotFoundWhenPurchaseMissing() throws Exception {
        when(getPurchaseUseCase.getById("PUR-404"))
                .thenThrow(new PurchaseNotFoundException("PUR-404"));

        mockMvc.perform(get("/api/v1/consumption/purchases/PUR-404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PURCHASE_NOT_FOUND"));
    }

    @Test
    void shouldReturnConflictWhenDuplicatePurchaseId() throws Exception {
        when(registerPurchaseUseCase.register(any()))
                .thenThrow(new DuplicatePurchaseException("PUR-100"));

        mockMvc.perform(post("/api/v1/consumption/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "PUR-100",
                                  "companyId": "COMP-01",
                                  "pharmacyId": "PHARM-01",
                                  "branchId": "BR-01",
                                  "employeeId": "EMP-01",
                                  "total": 8.50,
                                  "items": [
                                    {
                                      "productId": "MED-01",
                                      "name": "Losartan 50mg",
                                      "category": "Cardiologia",
                                      "qty": 1,
                                      "unitPrice": 8.50
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PURCHASE"));
    }

    private static JwtAuthenticationToken authentication(String role, String organizationId) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("user@farmalink.ec")
                .claim("organizationId", organizationId)
                .claim("roles", List.of(role))
                .build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private static Purchase samplePurchase(PurchaseStatus status) {
        PurchaseItem item = new PurchaseItem(1L, "MED-01", "Losartan 50mg", "Cardiologia", 1, new BigDecimal("8.50"));
        return new Purchase(
                "PUR-200", "COMP-01", "PHARM-01", "BR-01", "EMP-01",
                new BigDecimal("8.50"), Instant.parse("2026-12-12T12:00:00Z"), "2026-12",
                status, null, null, List.of(item)
        );
    }

    @Test
    void shouldListPurchasesForPharmacyForcingItsOwnPharmacyAndConvertingDates() throws Exception {
        when(listPurchasesUseCase.list(any()))
                .thenReturn(new PageResult<>(List.of(samplePurchase(PurchaseStatus.PENDING)), 0, 20, 1));

        mockMvc.perform(get("/api/v1/consumption/purchases")
                        .param("employeeId", "EMP-01")
                        .param("status", "PENDING")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .principal(authentication("PHARMACY", "PHARM-01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("PUR-200"))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        ArgumentCaptor<ListPurchasesQuery> captor = ArgumentCaptor.forClass(ListPurchasesQuery.class);
        verify(listPurchasesUseCase).list(captor.capture());
        ListPurchasesQuery sent = captor.getValue();
        assertEquals("PHARM-01", sent.pharmacyId());
        assertNull(sent.companyId());
        assertEquals("EMP-01", sent.employeeId());
        assertEquals(PurchaseStatus.PENDING, sent.status());
        assertEquals(Instant.parse("2026-12-01T00:00:00Z"), sent.occurredFrom());
        assertEquals(Instant.parse("2027-01-01T00:00:00Z"), sent.occurredTo());
    }

    @Test
    void shouldForceCompanyScopeForCompanyUsers() throws Exception {
        when(listPurchasesUseCase.list(any())).thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/v1/consumption/purchases")
                        .param("pharmacyId", "PHARM-09")
                        .principal(authentication("COMPANY", "COMP-01")))
                .andExpect(status().isOk());

        ArgumentCaptor<ListPurchasesQuery> captor = ArgumentCaptor.forClass(ListPurchasesQuery.class);
        verify(listPurchasesUseCase).list(captor.capture());
        assertEquals("COMP-01", captor.getValue().companyId());
        assertEquals("PHARM-09", captor.getValue().pharmacyId());
    }

    @Test
    void shouldRejectPharmacyUserAskingForAnotherPharmacy() throws Exception {
        mockMvc.perform(get("/api/v1/consumption/purchases")
                        .param("pharmacyId", "PHARM-OTHER")
                        .principal(authentication("PHARMACY", "PHARM-01")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verify(listPurchasesUseCase, never()).list(any());
    }

    @Test
    void shouldReturnBadRequestForInvalidStatusFilter() throws Exception {
        mockMvc.perform(get("/api/v1/consumption/purchases")
                        .param("status", "UNKNOWN")
                        .principal(authentication("ADMIN", "ORG-ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenDateRangeIsInverted() throws Exception {
        when(listPurchasesUseCase.list(any()))
                .thenThrow(new IllegalArgumentException("'from' must be before 'to'"));

        mockMvc.perform(get("/api/v1/consumption/purchases")
                        .param("from", "2026-12-31")
                        .param("to", "2026-12-01")
                        .principal(authentication("ADMIN", "ORG-ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
