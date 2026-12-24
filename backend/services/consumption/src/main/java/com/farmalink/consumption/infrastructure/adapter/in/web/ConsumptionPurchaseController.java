package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.GetConsumptionSummaryUseCase;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import com.farmalink.consumption.domain.port.in.ListPurchasesQuery;
import com.farmalink.consumption.domain.port.in.ListPurchasesUseCase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseItemCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
    private final ListPurchasesUseCase listPurchasesUseCase;

    public ConsumptionPurchaseController(
            RegisterPurchaseUseCase registerPurchaseUseCase,
            GetPurchaseUseCase getPurchaseUseCase,
            GetConsumptionSummaryUseCase getConsumptionSummaryUseCase,
            ListPurchasesUseCase listPurchasesUseCase
    ) {
        this.registerPurchaseUseCase = registerPurchaseUseCase;
        this.getPurchaseUseCase = getPurchaseUseCase;
        this.getConsumptionSummaryUseCase = getConsumptionSummaryUseCase;
        this.listPurchasesUseCase = listPurchasesUseCase;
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

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<PageResponse<PurchaseResponse>> listPurchases(
            @RequestParam(required = false) String companyId,
            @RequestParam(required = false) String pharmacyId,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) PurchaseStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication
    ) {
        CallerScope caller = CallerScope.from(authentication);
        // Fechas inclusivas en UTC: [from 00:00, to+1 00:00)
        PageResult<Purchase> result = listPurchasesUseCase.list(new ListPurchasesQuery(
                caller.companyFilter(companyId),
                caller.pharmacyFilter(pharmacyId),
                employeeId,
                status,
                from == null ? null : from.atStartOfDay(ZoneOffset.UTC).toInstant(),
                to == null ? null : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                page,
                size
        ));
        return ResponseEntity.ok(PageResponse.from(result, PurchaseResponse::fromDomain));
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