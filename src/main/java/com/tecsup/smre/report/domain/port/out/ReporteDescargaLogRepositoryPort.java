package com.tecsup.smre.report.domain.port.out;

import com.tecsup.smre.report.domain.model.ReporteDescargaLog;

import java.util.List;

public interface ReporteDescargaLogRepositoryPort {
    ReporteDescargaLog save(ReporteDescargaLog log);
    List<ReporteDescargaLog> findAllOrderByFechaDesc();
}
