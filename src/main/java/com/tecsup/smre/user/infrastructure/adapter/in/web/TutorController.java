package com.tecsup.smre.user.infrastructure.adapter.in.web;

import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.user.application.dto.request.EditarTutorRequest;
import com.tecsup.smre.user.application.dto.request.TutorRequest;
import com.tecsup.smre.user.application.dto.response.CambioPeriodoTutorResponse;
import com.tecsup.smre.user.application.dto.response.HabilitarPeriodoAnteriorResponse;
import com.tecsup.smre.user.application.dto.response.TutorResponse;
import com.tecsup.smre.user.domain.model.TutorPeriodoLog;
import com.tecsup.smre.user.domain.port.in.TutorUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/tutores")
public class TutorController {

    private final TutorUseCase tutorUseCase;

    public TutorController(TutorUseCase tutorUseCase) {
        this.tutorUseCase = tutorUseCase;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TutorResponse>> crear(@Valid @RequestBody TutorRequest request) {
        TutorResponse response = tutorUseCase.crear(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Tutor registrado correctamente"));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('TUTOR')")
    public ResponseEntity<ApiResponse<List<TutorResponse>>> listar(
            @RequestParam(value = "soloHabilitadosPeriodoActivo", required = false, defaultValue = "false") boolean soloHabilitadosPeriodoActivo) {
        List<TutorResponse> tutores = tutorUseCase.listar();
        if (soloHabilitadosPeriodoActivo) {
            tutores = tutores.stream()
                    .filter(t -> t.isActivo() && t.isHabilitadoPeriodoActivo() && !"ADMIN".equals(t.getRol()))
                    .toList();
        }
        return ResponseEntity.ok(ApiResponse.success(tutores, "Tutores obtenidos correctamente"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TutorResponse>> obtener(@PathVariable Long id) {
        TutorResponse response = tutorUseCase.obtener(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Tutor obtenido correctamente"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TutorResponse>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody EditarTutorRequest request) {
        TutorResponse response = tutorUseCase.actualizar(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Tutor actualizado correctamente"));
    }

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> cambiarEstado(
            @PathVariable Long id,
            @RequestParam boolean activo) {
        tutorUseCase.cambiarEstado(id, activo);
        return ResponseEntity.ok(ApiResponse.success(null,
                activo ? "Tutor activado correctamente" : "Tutor desactivado correctamente"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Long id) {
        tutorUseCase.eliminar(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Tutor eliminado correctamente"));
    }

    @PutMapping("/{id}/rol")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> cambiarRol(
            @PathVariable Long id,
            @RequestParam com.tecsup.smre.auth.domain.model.Role rol,
            org.springframework.security.core.Authentication authentication) {
        String adminEmail = authentication != null ? authentication.getName() : "SISTEMA";
        String mensaje = tutorUseCase.cambiarRol(id, rol, adminEmail);
        return ResponseEntity.ok(ApiResponse.success(mensaje, mensaje));
    }

    @PutMapping("/{id}/periodo-activo")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<CambioPeriodoTutorResponse>> cambiarHabilitacionPeriodoActivo(
            @PathVariable Long id,
            @RequestParam boolean habilitado,
            @RequestParam(value = "confirmar", required = false, defaultValue = "false") boolean confirmar,
            org.springframework.security.core.Authentication authentication) {
        String adminEmail = authentication != null ? authentication.getName() : "SISTEMA";
        CambioPeriodoTutorResponse res = tutorUseCase.cambiarHabilitacionPeriodoActivo(id, habilitado, confirmar, adminEmail);
        String msg = res.isConfirmacionRequerida()
                ? "Confirmación requerida para quitar al tutor del periodo activo"
                : (res.isHabilitado() ? "Tutor habilitado en el periodo activo" : "Tutor quitado del periodo activo");
        return ResponseEntity.ok(ApiResponse.success(res, msg));
    }

    @PostMapping("/habilitar-periodo-anterior")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<HabilitarPeriodoAnteriorResponse>> habilitarDesdePeriodoAnterior(
            org.springframework.security.core.Authentication authentication) {
        String adminEmail = authentication != null ? authentication.getName() : "SISTEMA";
        HabilitarPeriodoAnteriorResponse res = tutorUseCase.habilitarDesdePeriodoAnterior(adminEmail);
        String msg = String.format("Se habilitaron %d tutor(es) desde %s hacia %s (%d ya estaban habilitados).",
                res.getHabilitadosCount(), res.getPeriodoAnterior(), res.getPeriodoActivo(), res.getYaHabilitadosCount());
        return ResponseEntity.ok(ApiResponse.success(res, msg));
    }

    @GetMapping("/periodos/log")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<List<TutorPeriodoLog>>> listarHistorialPeriodos() {
        List<TutorPeriodoLog> logs = tutorUseCase.listarHistorialPeriodos();
        return ResponseEntity.ok(ApiResponse.success(logs, "Historial de habilitación por periodo obtenido correctamente"));
    }
}