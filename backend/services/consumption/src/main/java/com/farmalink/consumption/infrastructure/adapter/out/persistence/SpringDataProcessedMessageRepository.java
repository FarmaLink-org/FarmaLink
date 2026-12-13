package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProcessedMessageRepository extends JpaRepository<ProcessedMessageEntity, String> {
}