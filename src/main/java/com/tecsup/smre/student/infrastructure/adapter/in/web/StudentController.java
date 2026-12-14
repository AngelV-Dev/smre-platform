package com.tecsup.smre.student.infrastructure.adapter.in.web;

import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.security.UserPrincipal;
import com.tecsup.smre.student.application.dto.request.CorregirAlumnoRequest;
import com.tecsup.smre.student.application.dto.request.CrearAlumnoEspecialRequest;
import com.tecsup.smre.student.application.dto.request.StudentRequest;
import com.tecsup.smre.student.application.dto.response.AlumnoAuditLogDto;
import com.tecsup.smre.student.application.dto.response.AlumnoCarreraHistorialDto;
import com.tecsup.smre.student.application.dto.response.StudentResponse;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.in.ManageStudentUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final ManageStudentUseCase manageStudentUseCase;

    public StudentController(ManageStudentUseCase manageStudentUseCase) {
        this.manageStudentUseCase = manageStudentUseCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('TUTOR')")
    public ResponseEntity<ApiResponse<List<StudentResponse>>> findAll(
            @RequestParam(value = "estado", required = false) String estadoParam) {
        List<StudentResponse> alumnos;
        if (estadoParam != null && !estadoParam.trim().isEmpty()) {
            String ep = estadoParam.trim().toUpperCase();
            if ("TODOS".equals(ep)) {
                List<StudentResponse> activos = manageStudentUseCase.findByEstado(EstadoAlumno.ACTIVO);
                List<StudentResponse> susp = manageStudentUseCase.findByEstado(EstadoAlumno.SUSPENDIDO);
                java.util.List<StudentResponse> todos = new java.util.ArrayList<>(activos);
                todos.addAll(susp);
                alumnos = todos;
            } else if ("SUSPENDIDO".equals(ep) || "SUSPENSION_TEMPORAL".equals(ep)) {
                alumnos = manageStudentUseCase.findByEstado(EstadoAlumno.SUSPENDIDO);
            } else {
                alumnos = manageStudentUseCase.findByEstado(EstadoAlumno.ACTIVO);
            }
        } else {
            // Lista normal: solo alumnos activos
            alumnos = manageStudentUseCase.findAll();
        }
        return ResponseEntity.ok(
                ApiResponse.success(alumnos, "Alumnos obtenidos correctamente"));
    }

    @GetMapping("/codigo/{codigo}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TUTOR')")
    public ResponseEntity<ApiResponse<StudentResponse>> findByCodigo(@PathVariable String codigo) {
        return manageStudentUseCase.findByCodigo(codigo)
                .map(al -> ResponseEntity.ok(ApiResponse.success(al, "Alumno encontrado")))
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró alumno con código: " + codigo));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TUTOR')")
    public ResponseEntity<ApiResponse<StudentResponse>> findById(@PathVariable Long id) {
        return manageStudentUseCase.findById(id)
                .map(al -> ResponseEntity.ok(ApiResponse.success(al, "Alumno encontrado")))
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró alumno con id: " + id));
    }

    @PutMapping("/{id}/corregir")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StudentResponse>> corregir(
            @PathVariable Long id,
            @Valid @RequestBody CorregirAlumnoRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        StudentResponse response = manageStudentUseCase.corregir(
                id,
                request,
                principal != null ? principal.getUsuario() : null
        );
        return ResponseEntity.ok(ApiResponse.success(response, "Datos del alumno corregidos exitosamente"));
    }

    @PostMapping("/{id}/asignar-especial")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<StudentResponse>> asignarAlumnoEspecial(
            @PathVariable Long id,
            @Valid @RequestBody com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        StudentResponse response = manageStudentUseCase.asignarAlumnoEspecial(
                id,
                request,
                principal != null ? principal.getUsuario() : null
        );
        return ResponseEntity.ok(ApiResponse.success(response, "Alumno asignado como Alumno Especial exitosamente"));
    }

    @GetMapping("/{id}/historial-carreras")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TUTOR')")
    public ResponseEntity<ApiResponse<List<AlumnoCarreraHistorialDto>>> getHistorialCarreras(@PathVariable Long id) {
        List<AlumnoCarreraHistorialDto> historial = manageStudentUseCase.getHistorialCarreras(id);
        return ResponseEntity.ok(ApiResponse.success(historial, "Historial de carreras obtenido correctamente"));
    }

    @GetMapping("/{id}/auditoria")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AlumnoAuditLogDto>>> getAuditLogs(@PathVariable Long id) {
        List<AlumnoAuditLogDto> auditLogs = manageStudentUseCase.getAuditLogs(id);
        return ResponseEntity.ok(ApiResponse.success(auditLogs, "Registro de auditoría obtenido correctamente"));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('TUTOR')")
    public ResponseEntity<ApiResponse<StudentResponse>> create(@Valid @RequestBody StudentRequest request) {
        StudentResponse response = manageStudentUseCase.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Alumno registrado correctamente"));
    }

    @PostMapping("/especial")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADMIN_TUTOR')")
    public ResponseEntity<ApiResponse<StudentResponse>> createEspecial(
            @Valid @RequestBody CrearAlumnoEspecialRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        StudentResponse response = manageStudentUseCase.crearAlumnoEspecial(
                request,
                principal != null ? principal.getUsuario() : null
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Alumno especial registrado correctamente"));
    }

    @PostMapping("/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<StudentResponse>>> uploadCsv(@RequestParam("file") MultipartFile file) {
        List<StudentResponse> importados = manageStudentUseCase.uploadCsv(file);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(importados, importados.size() + " alumnos importados correctamente"));
    }
}