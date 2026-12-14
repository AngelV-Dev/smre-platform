package com.tecsup.smre.report.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JpaReporteDescargaLogRepository extends JpaRepository<ReporteDescargaLogEntity, Long> {
    List<ReporteDescargaLogEntity> findAllByOrderByFechaDesc();
}
