package com.farmalink.workforce.infrastructure.adapter.out.persistence;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.PageResult;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public class EmployeePersistenceAdapter implements EmployeeRepositoryPort {

    private final SpringDataEmployeeRepository repository;

    public EmployeePersistenceAdapter(SpringDataEmployeeRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsById(String id) {
        return repository.existsById(id);
    }

    @Override
    public Employee save(Employee employee) {
        return repository.save(EmployeeEntity.fromDomain(employee)).toDomain();
    }

    @Override
    public Optional<Employee> findById(String id) {
        return repository.findById(id).map(EmployeeEntity::toDomain);
    }

    @Override
    public PageResult<Employee> search(String companyId, String query, EmployeeStatus status, int page, int size) {
        Specification<EmployeeEntity> spec = (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (companyId != null && !companyId.isBlank()) {
                predicates.add(cb.equal(root.get("companyId"), companyId.trim()));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.get("id")), pattern, '\\'),
                        cb.like(cb.lower(root.get("department")), pattern, '\\')
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<EmployeeEntity> result = repository.findAll(
                spec,
                PageRequest.of(page, size, Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id")))
        );
        List<Employee> items = result.getContent().stream().map(EmployeeEntity::toDomain).toList();
        return new PageResult<>(items, page, size, result.getTotalElements());
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
