package com.tecsup.smre.career.infrastructure.adapter.in.web;

import com.tecsup.smre.career.application.dto.request.ActualizarDuracionCarreraRequest;
import com.tecsup.smre.career.application.dto.request.CrearCarreraRequest;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.port.in.ManageCarreraUseCase;
import com.tecsup.smre.common.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<CarreraResponseDto>> crear(@Valid @RequestBody CrearCarreraRequest request) {
        CarreraResponseDto creada = manageCarreraUseCase.crearCarrera(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(creada, "Carrera creada exitosamente"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Long id) {
        manageCarreraUseCase.eliminarCarrera(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Carrera eliminada exitosamente"));
    }

    @PutMapping("/{id}/duracion")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<CarreraResponseDto>> actualizarDuracion(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarDuracionCarreraRequest request) {
        CarreraResponseDto actualizada = manageCarreraUseCase.actualizarDuracion(id, request);
        return ResponseEntity.ok(ApiResponse.success(actualizada, "Duracion de carrera actualizada correctamente"));
    }
}