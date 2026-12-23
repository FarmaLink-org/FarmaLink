package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataOutboxEventRepository extends JpaRepository<OutboxEventEntity, String> {
    List<OutboxEventEntity> findByProcessedAtIsNullOrderByCreatedAtAsc();
    long countByProcessedAtIsNull();
}