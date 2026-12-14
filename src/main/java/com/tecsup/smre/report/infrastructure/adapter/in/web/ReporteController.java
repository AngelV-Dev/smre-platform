package com.tecsup.smre.report.infrastructure.adapter.in.web;

import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData;
import com.tecsup.smre.report.domain.model.ReporteDescargaLog;
import com.tecsup.smre.report.domain.port.in.GenerarReporteGeneralUseCase;
import com.tecsup.smre.report.domain.port.out.ReporteDescargaLogRepositoryPort;
import com.tecsup.smre.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reportes")
@PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
public class ReporteController {

    private final GenerarReporteGeneralUseCase generarReporteGeneralUseCase;
    private final ReporteDescargaLogRepositoryPort logRepositoryPort;

    public ReporteController(GenerarReporteGeneralUseCase generarReporteGeneralUseCase,
                             @Autowired(required = false) ReporteDescargaLogRepositoryPort logRepositoryPort) {
        this.generarReporteGeneralUseCase = generarReporteGeneralUseCase;
        this.logRepositoryPort = logRepositoryPort;
    }

    @GetMapping("/periodos")
    public ResponseEntity<ApiResponse<List<String>>> listarPeriodos() {
        List<String> periodos = generarReporteGeneralUseCase.listarPeriodosDisponibles();
        return ResponseEntity.ok(ApiResponse.success(periodos, "Periodos disponibles obtenidos correctamente"));
    }

    @GetMapping("/general/preview")
    public ResponseEntity<ApiResponse<ReporteGeneralData>> obtenerVistaPrevia(
            @RequestParam(value = "periodo", required = false) String periodo,
            @AuthenticationPrincipal UserPrincipal principal) {
        ReporteGeneralData data = generarReporteGeneralUseCase.obtenerVistaPrevia(
                periodo, principal != null ? principal.getUsuario() : null);
        return ResponseEntity.ok(ApiResponse.success(data, "Vista previa del reporte generada correctamente"));
    }

    @GetMapping("/general/excel")
    public ResponseEntity<byte[]> descargarExcel(
            @RequestParam(value = "periodo", required = false) String periodo,
            @RequestParam(value = "incluirDetalle", required = false, defaultValue = "false") boolean incluirDetalle,
            @AuthenticationPrincipal UserPrincipal principal) {
        byte[] excel = generarReporteGeneralUseCase.generarExcel(
                periodo, incluirDetalle, principal != null ? principal.getUsuario() : null);

        String periodoNombre = (periodo != null && !periodo.isBlank()) ? periodo.trim() : "activo";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("reporte_general_" + periodoNombre + ".xlsx")
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(excel);
    }

    @GetMapping("/log")
    public ResponseEntity<ApiResponse<List<ReporteDescargaLog>>> listarHistorialDescargas() {
        List<ReporteDescargaLog> logs = logRepositoryPort != null ? logRepositoryPort.findAllOrderByFechaDesc() : List.of();
        return ResponseEntity.ok(ApiResponse.success(logs, "Historial de descargas obtenido correctamente"));
    }
}
