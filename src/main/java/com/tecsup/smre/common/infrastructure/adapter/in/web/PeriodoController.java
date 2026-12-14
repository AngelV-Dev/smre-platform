package com.tecsup.smre.common.infrastructure.adapter.in.web;

import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.common.dto.PeriodoActivoRequest;
import com.tecsup.smre.common.dto.PeriodoActivoResponse;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/periodo-activo")
public class PeriodoController {

    private final PeriodoAcademicoService periodoAcademicoService;

    public PeriodoController(PeriodoAcademicoService periodoAcademicoService) {
        this.periodoAcademicoService = periodoAcademicoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TUTOR', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<PeriodoActivoResponse>> getPeriodoActivo() {
        String periodo = periodoAcademicoService.getPeriodoActivo();
        PeriodoActivoResponse response = PeriodoActivoResponse.builder()
                .periodo(periodo)
                .descripcion("Periodo académico actualmente activo en la plataforma")
                .build();
        return ResponseEntity.ok(ApiResponse.success(response, "Periodo activo obtenido exitosamente"));
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<PeriodoActivoResponse>> setPeriodoActivo(
            @Valid @RequestBody PeriodoActivoRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        String usuario = (principal != null && principal.getUsuario() != null)
                ? principal.getUsuario().getEmail()
                : "ADMIN";

        String nuevoPeriodo = periodoAcademicoService.setPeriodoActivo(request.getPeriodo(), usuario);

        PeriodoActivoResponse response = PeriodoActivoResponse.builder()
                .periodo(nuevoPeriodo)
                .descripcion("Periodo académico actualizado exitosamente")
                .build();
        return ResponseEntity.ok(ApiResponse.success(response, "Periodo activo actualizado exitosamente a: " + nuevoPeriodo));
    }
}
