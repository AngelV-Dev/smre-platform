package com.tecsup.smre.career.infrastructure.adapter.in.web;

import com.tecsup.smre.career.application.dto.request.ActualizarDuracionCarreraRequest;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.port.in.ManageCarreraUseCase;
import com.tecsup.smre.common.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/carreras")
public class CarreraController {

    private final ManageCarreraUseCase manageCarreraUseCase;

    public CarreraController(ManageCarreraUseCase manageCarreraUseCase) {
        this.manageCarreraUseCase = manageCarreraUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TUTOR', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<List<CarreraResponseDto>>> listar() {
        List<CarreraResponseDto> carreras = manageCarreraUseCase.listarCarreras();
        return ResponseEntity.ok(ApiResponse.success(carreras, "Carreras obtenidas exitosamente"));
    }

    @PutMapping("/{id}/duracion")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CarreraResponseDto>> actualizarDuracion(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarDuracionCarreraRequest request) {
        CarreraResponseDto actualizada = manageCarreraUseCase.actualizarDuracion(id, request);
        return ResponseEntity.ok(ApiResponse.success(actualizada, "Duración de carrera actualizada correctamente"));
    }
}
