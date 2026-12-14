package com.tecsup.smre.report.domain.port.in;

import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData;

import java.util.List;

public interface GenerarReporteGeneralUseCase {
    List<String> listarPeriodosDisponibles();
    ReporteGeneralData obtenerVistaPrevia(String periodo, Usuario solicitante);
    byte[] generarExcel(String periodo, boolean incluirDetalle, Usuario solicitante);
}
