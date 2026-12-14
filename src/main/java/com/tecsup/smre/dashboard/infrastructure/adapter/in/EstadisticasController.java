package com.tecsup.smre.dashboard.infrastructure.adapter.in;

import com.tecsup.smre.dashboard.application.dto.response.AlumnoAltoRiesgoResponse;
import com.tecsup.smre.dashboard.application.dto.response.EstadisticasGeneralesResponse;
import com.tecsup.smre.dashboard.application.dto.response.EstadisticasPorTutorResponse;
import com.tecsup.smre.dashboard.domain.port.in.GetAlumnosAltoRiesgoUseCase;
import com.tecsup.smre.dashboard.domain.port.in.GetEstadisticasPorTutorUseCase;
import com.tecsup.smre.dashboard.domain.port.in.GetEstadisticasUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/estadisticas")
public class EstadisticasController {

    private final GetEstadisticasUseCase getEstadisticasUseCase;
    private final GetEstadisticasPorTutorUseCase getEstadisticasPorTutorUseCase;
    private final GetAlumnosAltoRiesgoUseCase getAlumnosAltoRiesgoUseCase;

    public EstadisticasController(GetEstadisticasUseCase getEstadisticasUseCase,
                                  GetEstadisticasPorTutorUseCase getEstadisticasPorTutorUseCase,
                                  GetAlumnosAltoRiesgoUseCase getAlumnosAltoRiesgoUseCase) {
        this.getEstadisticasUseCase = getEstadisticasUseCase;
        this.getEstadisticasPorTutorUseCase = getEstadisticasPorTutorUseCase;
        this.getAlumnosAltoRiesgoUseCase = getAlumnosAltoRiesgoUseCase;
    }

    @GetMapping
    public ResponseEntity<EstadisticasGeneralesResponse> generales(
            @RequestParam(required = false) String carrera,
            @RequestParam(required = false) String ciclo,
            @RequestParam(required = false) String periodo) {
        return ResponseEntity.ok(getEstadisticasUseCase.obtenerEstadisticasGenerales(carrera, ciclo, periodo));
    }

    @GetMapping("/por-tutor")
    public ResponseEntity<List<EstadisticasPorTutorResponse>> porTutor(
            @RequestParam(required = false) String periodo) {
        return ResponseEntity.ok(getEstadisticasPorTutorUseCase.obtenerEntrevistasPorTutor(periodo));
    }

    @GetMapping("/alto-riesgo")
    public ResponseEntity<List<AlumnoAltoRiesgoResponse>> altoRiesgo(
            @RequestParam(required = false) String periodo) {
        return ResponseEntity.ok(getAlumnosAltoRiesgoUseCase.obtenerAlumnosAltoRiesgo(periodo));
    }

    @GetMapping("/alumnos-riesgo")
    public ResponseEntity<List<com.tecsup.smre.dashboard.application.dto.response.AlumnoRiesgoEstadistica>> alumnosRiesgo(
            @RequestParam(required = false) String periodo) {
        return ResponseEntity.ok(getEstadisticasUseCase.obtenerAlumnosRiesgo(periodo));
    }
}