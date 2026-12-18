package com.farmalink.organization.infrastructure.adapter.in.web;

import com.farmalink.organization.domain.port.in.GetPharmacyByIdUseCase;
import com.farmalink.organization.infrastructure.adapter.out.persistence.CompanyEntity;
import com.farmalink.organization.infrastructure.adapter.out.persistence.CompanyRepository;
import com.farmalink.organization.infrastructure.adapter.out.persistence.PharmacyEntity;
import com.farmalink.organization.infrastructure.adapter.out.persistence.PharmacyRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
@RequestMapping("/api/v1/organizations")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class OrganizationDirectoryController {

    public record CreateOrganizationRequest(String taxId, String legalName, String tradeName) {}

    private final CompanyRepository companyRepository;
    private final PharmacyRepository pharmacyRepository;
    private final GetPharmacyByIdUseCase getPharmacyByIdUseCase;

    public OrganizationDirectoryController(
            CompanyRepository companyRepository,
            PharmacyRepository pharmacyRepository,
            GetPharmacyByIdUseCase getPharmacyByIdUseCase
    ) {
        this.companyRepository = companyRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.getPharmacyByIdUseCase = getPharmacyByIdUseCase;
    }

    @GetMapping("/companies")
    public List<CompanyEntity> listCompanies() {
        return companyRepository.findAll();
    }

    @PostMapping("/companies")
    public ResponseEntity<CompanyEntity> createCompany(@RequestBody CreateOrganizationRequest request) {
        CompanyEntity entity = new CompanyEntity();
        entity.setId(UUID.randomUUID());
        entity.setTaxId(request.taxId().trim());
        entity.setLegalName(request.legalName().trim());
        entity.setTradeName(request.tradeName().trim());
        entity.setActive(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(companyRepository.save(entity));
    }

    @GetMapping("/pharmacies")
    public List<PharmacyEntity> listPharmacies() {
        return pharmacyRepository.findAll();
    }

    @GetMapping("/pharmacies/{id}")
    public ResponseEntity<PharmacyResponseDto> getPharmacyById(@PathVariable("id") UUID id) {
        return getPharmacyByIdUseCase.getPharmacyById(id)
                .map(PharmacyResponseDto::fromDomain)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/pharmacies")
    public ResponseEntity<PharmacyEntity> createPharmacy(@RequestBody CreateOrganizationRequest request) {
        PharmacyEntity entity = new PharmacyEntity();
        entity.setId(UUID.randomUUID());
        entity.setTaxId(request.taxId().trim());
        entity.setLegalName(request.legalName().trim());
        entity.setTradeName(request.tradeName().trim());
        entity.setActive(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyRepository.save(entity));
    }
}