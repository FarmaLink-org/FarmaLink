package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.ListPurchasesQuery;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public class PurchasePersistenceAdapter implements PurchaseRepositoryPort {

    private final SpringDataConsumptionRepository repository;

    public PurchasePersistenceAdapter(SpringDataConsumptionRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsById(String id) {
        return repository.existsById(id);
    }

    @Override
    public Purchase save(Purchase purchase) {
        return repository.save(ConsumptionEntity.fromDomain(purchase)).toDomain();
    }

    @Override
    public Optional<Purchase> findById(String id) {
        return repository.findById(id).map(ConsumptionEntity::toDomain);
    }

    @Override
    public PageResult<Purchase> search(ListPurchasesQuery query) {
        Specification<ConsumptionEntity> spec = (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.companyId() != null) {
                predicates.add(cb.equal(root.get("companyId"), query.companyId()));
            }
            if (query.pharmacyId() != null) {
                predicates.add(cb.equal(root.get("pharmacyId"), query.pharmacyId()));
            }
            if (query.employeeId() != null) {
                predicates.add(cb.equal(root.get("employeeId"), query.employeeId()));
            }
            if (query.status() != null) {
                predicates.add(statusPredicate(root, cb, query.status()));
            }
            if (query.occurredFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<java.time.Instant>get("occurredAt"), query.occurredFrom()));
            }
            if (query.occurredTo() != null) {
                predicates.add(cb.lessThan(root.<java.time.Instant>get("occurredAt"), query.occurredTo()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<ConsumptionEntity> result = repository.findAll(
                spec,
                PageRequest.of(
                        query.page(),
                        query.size(),
                        Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))
                )
        );
        List<Purchase> items = result.getContent().stream().map(ConsumptionEntity::toDomain).toList();
        return new PageResult<>(items, query.page(), query.size(), result.getTotalElements());
    }

    /**
     * El estado de dominio se guarda con el vocabulario del esquema:
     * PENDING y CONFIRMED son "VALIDATED" (PENDING lleva el marcador en void_reason) y REJECTED es "VOIDED".
     * Ver ConsumptionEntity.fromDomain / toDomain.
     */
    private static Predicate statusPredicate(Root<ConsumptionEntity> root, CriteriaBuilder cb, PurchaseStatus status) {
        return switch (status) {
            case PENDING -> cb.and(
                    cb.equal(root.get("status"), "VALIDATED"),
                    cb.equal(root.get("voidReason"), ConsumptionEntity.PENDING_MARKER)
            );
            case CONFIRMED -> cb.and(
                    cb.equal(root.get("status"), "VALIDATED"),
                    cb.or(
                            cb.isNull(root.get("voidReason")),
                            cb.notEqual(root.get("voidReason"), ConsumptionEntity.PENDING_MARKER)
                    )
            );
            case REJECTED -> cb.equal(root.get("status"), "VOIDED");
        };
    }
}
