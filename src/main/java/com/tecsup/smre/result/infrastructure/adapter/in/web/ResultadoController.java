package com.tecsup.smre.result.infrastructure.adapter.in.web;

import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.result.application.dto.response.ResultadoResponseDto;
import com.tecsup.smre.result.domain.port.in.ExportarHistorialAlumnoUseCase;
import com.tecsup.smre.result.domain.port.in.ExportarResultadoUseCase;
import com.tecsup.smre.result.domain.port.in.GetHistorialEntrevistasUseCase;
import com.tecsup.smre.result.domain.port.in.GetResultadoEntrevistaUseCase;
import com.tecsup.smre.security.UserPrincipal;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ResultadoController {

    private final GetResultadoEntrevistaUseCase getResultadoEntrevistaUseCase;
    private final GetHistorialEntrevistasUseCase getHistorialEntrevistasUseCase;
    private final ExportarResultadoUseCase exportarResultadoUseCase;
    private final ExportarHistorialAlumnoUseCase exportarHistorialAlumnoUseCase;

    public ResultadoController(GetResultadoEntrevistaUseCase getResultadoEntrevistaUseCase,
                                GetHistorialEntrevistasUseCase getHistorialEntrevistasUseCase,
                                ExportarResultadoUseCase exportarResultadoUseCase,
                                ExportarHistorialAlumnoUseCase exportarHistorialAlumnoUseCase) {
        this.getResultadoEntrevistaUseCase = getResultadoEntrevistaUseCase;
        this.getHistorialEntrevistasUseCase = getHistorialEntrevistasUseCase;
        this.exportarResultadoUseCase = exportarResultadoUseCase;
        this.exportarHistorialAlumnoUseCase = exportarHistorialAlumnoUseCase;
    }

    @GetMapping("/api/entrevistas/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TUTOR')")
    public ResponseEntity<ApiResponse<ResultadoResponseDto>> getResultado(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        ResultadoResponseDto resultado =
                getResultadoEntrevistaUseCase.getResultado(id, principal.getUsuario());
        return ResponseEntity.ok(ApiResponse.success(resultado, "Resultado obtenido correctamente"));
    }

    @GetMapping("/api/entrevistas/historial/{alumnoId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TUTOR')")
    public ResponseEntity<ApiResponse<List<ResultadoResponseDto>>> getHistorial(
            @PathVariable Long alumnoId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<ResultadoResponseDto> historial =
                getHistorialEntrevistasUseCase.getHistorial(alumnoId, principal.getUsuario());
        return ResponseEntity.ok(ApiResponse.success(historial, "Historial obtenido correctamente"));
    }

    @GetMapping("/api/entrevistas/{id}/exportar")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<byte[]> exportar(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        byte[] csv = exportarResultadoUseCase.exportar(id, principal.getUsuario());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(
            ContentDisposition.attachment()
                .filename("resultado_entrevista_" + id + ".xlsx")
                .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(csv);
    }

    @GetMapping("/api/entrevistas/alumno/{alumnoId}/exportar-excel")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR', 'TUTOR')")
    public ResponseEntity<byte[]> exportarHistorialAlumno(
            @PathVariable Long alumnoId,
            @AuthenticationPrincipal UserPrincipal principal) {
        byte[] excel = exportarHistorialAlumnoUseCase.exportarHistorialAlumno(alumnoId, principal.getUsuario());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("historial_entrevistas_alumno_" + alumnoId + ".xlsx")
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(excel);
    }
}