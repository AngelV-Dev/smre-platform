package com.tecsup.smre.report.infrastructure.adapter.out.persistence;

import com.tecsup.smre.report.domain.model.ReporteDescargaLog;
import com.tecsup.smre.report.domain.port.out.ReporteDescargaLogRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReporteDescargaLogRepositoryAdapter implements ReporteDescargaLogRepositoryPort {

    private final JpaReporteDescargaLogRepository jpaRepository;

    public ReporteDescargaLogRepositoryAdapter(JpaReporteDescargaLogRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public ReporteDescargaLog save(ReporteDescargaLog log) {
        ReporteDescargaLogEntity entity = ReporteDescargaLogEntity.builder()
                .id(log.getId())
                .usuarioEmail(log.getUsuarioEmail())
                .usuarioNombre(log.getUsuarioNombre())
                .periodo(log.getPeriodo())
                .incluirDetalle(log.isIncluirDetalle())
                .fecha(log.getFecha())
                .build();
        ReporteDescargaLogEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public List<ReporteDescargaLog> findAllOrderByFechaDesc() {
        return jpaRepository.findAllByOrderByFechaDesc().stream()
                .map(this::toDomain)
                .toList();
    }

    private ReporteDescargaLog toDomain(ReporteDescargaLogEntity e) {
        return ReporteDescargaLog.builder()
                .id(e.getId())
                .usuarioEmail(e.getUsuarioEmail())
                .usuarioNombre(e.getUsuarioNombre())
                .periodo(e.getPeriodo())
                .incluirDetalle(e.isIncluirDetalle())
                .fecha(e.getFecha())
                .build();
    }
}
