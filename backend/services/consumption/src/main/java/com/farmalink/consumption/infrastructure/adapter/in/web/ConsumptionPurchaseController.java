package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.GetConsumptionSummaryUseCase;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseItemCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/consumption/purchases")
public class ConsumptionPurchaseController {

    private final RegisterPurchaseUseCase registerPurchaseUseCase;
    private final GetPurchaseUseCase getPurchaseUseCase;
    private final GetConsumptionSummaryUseCase getConsumptionSummaryUseCase;

    public ConsumptionPurchaseController(
            RegisterPurchaseUseCase registerPurchaseUseCase,
            GetPurchaseUseCase getPurchaseUseCase,
            GetConsumptionSummaryUseCase getConsumptionSummaryUseCase
    ) {
        this.registerPurchaseUseCase = registerPurchaseUseCase;
        this.getPurchaseUseCase = getPurchaseUseCase;
        this.getConsumptionSummaryUseCase = getConsumptionSummaryUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<PurchaseResponse> createPurchase(@Valid @RequestBody CreatePurchaseRequest request) {
        List<RegisterPurchaseItemCommand> itemCommands = request.items().stream()
                .map(item -> new RegisterPurchaseItemCommand(
                        item.productId(),
                        item.name(),
                        item.category(),
                        item.qty(),
                        item.unitPrice()
                ))
                .toList();

        RegisterPurchaseCommand command = new RegisterPurchaseCommand(
                request.id(),
                request.companyId(),
                request.pharmacyId(),
                request.branchId(),
                request.employeeId(),
                request.total(),
                request.occurredAt(),
                request.period(),
                request.registeredBy(),
                itemCommands
        );

        Purchase created = registerPurchaseUseCase.register(command);
        return ResponseEntity
                .created(URI.create("/api/v1/consumption/purchases/" + created.getId()))
                .body(PurchaseResponse.fromDomain(created));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<List<ConsumptionSummaryResponse>> getPurchaseSummary(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String period
    ) {
        List<ConsumptionSummaryResponse> summaries = getConsumptionSummaryUseCase.getSummary(employeeId, period)
                .stream()
                .map(ConsumptionSummaryResponse::fromDomain)
                .toList();
        return ResponseEntity.ok(summaries);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<PurchaseResponse> getPurchaseById(@PathVariable String id) {
        Purchase purchase = getPurchaseUseCase.getById(id);
        return ResponseEntity.ok(PurchaseResponse.fromDomain(purchase));
    }
}