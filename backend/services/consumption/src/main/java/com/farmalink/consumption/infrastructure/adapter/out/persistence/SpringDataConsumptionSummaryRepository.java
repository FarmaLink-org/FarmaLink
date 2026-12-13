package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataConsumptionSummaryRepository extends JpaRepository<ConsumptionSummaryEntity, Long> {
    Optional<ConsumptionSummaryEntity> findByEmployeeIdAndPeriod(String employeeId, String period);
    List<ConsumptionSummaryEntity> findByEmployeeIdOrderByPeriodDesc(String employeeId);
    List<ConsumptionSummaryEntity> findByPeriodOrderByEmployeeIdAsc(String period);
    List<ConsumptionSummaryEntity> findAllByOrderByEmployeeIdAscPeriodDesc();
}