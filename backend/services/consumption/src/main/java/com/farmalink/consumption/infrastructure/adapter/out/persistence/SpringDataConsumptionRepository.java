package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataConsumptionRepository extends JpaRepository<ConsumptionEntity, String>, JpaSpecificationExecutor<ConsumptionEntity> {
}
