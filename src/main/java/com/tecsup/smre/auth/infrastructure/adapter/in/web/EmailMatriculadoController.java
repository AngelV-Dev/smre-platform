package com.tecsup.smre.auth.infrastructure.adapter.in.web;

import com.tecsup.smre.auth.application.dto.request.EmailMatriculadoRequest;
import com.tecsup.smre.auth.domain.model.EmailMatriculado;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/emails-matriculados")
@PreAuthorize("hasRole('ADMIN')")
public class EmailMatriculadoController {

    private final EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;

    public EmailMatriculadoController(EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort,
                                      UsuarioRepositoryPort usuarioRepositoryPort,
                                      TutorRepositoryPort tutorRepositoryPort) {
        this.emailMatriculadoRepositoryPort = emailMatriculadoRepositoryPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<EmailMatriculado>>> listar() {
        List<EmailMatriculado> emails = emailMatriculadoRepositoryPort.findAll();
        return ResponseEntity.ok(ApiResponse.success(emails, "Correos matriculados obtenidos correctamente"));
    }

    @GetMapping("/disponibles")
    public ResponseEntity<ApiResponse<List<String>>> listarDisponibles() {
        List<EmailMatriculado> todos = emailMatriculadoRepositoryPort.findAll();
        List<String> disponibles = todos.stream()
                .map(EmailMatriculado::getEmail)
                .filter(e -> e != null && !e.isBlank())
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(e -> !tutorRepositoryPort.existsByEmail(e) && usuarioRepositoryPort.findByEmail(e).isEmpty())
                .distinct()
                .sorted()
                .toList();
        return ResponseEntity.ok(ApiResponse.success(disponibles, "Correos matriculados disponibles obtenidos correctamente"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EmailMatriculado>> matricular(@Valid @RequestBody EmailMatriculadoRequest request) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";

        if (!email.endsWith("@tecsup.edu.pe")) {
            throw new BadRequestException("Solo se permiten correos de Tecsup (@tecsup.edu.pe)");
        }

        if (emailMatriculadoRepositoryPort.existsByEmail(email)) {
            throw new BadRequestException("El correo " + email + " ya se encuentra matriculado en el sistema");
        }

        EmailMatriculado nuevo = EmailMatriculado.builder()
                .email(email)
                .fechaRegistro(LocalDateTime.now())
                .build();

        EmailMatriculado guardado = emailMatriculadoRepositoryPort.save(nuevo);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(guardado, "Correo matriculado exitosamente"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> desmatricular(@PathVariable Long id) {
        emailMatriculadoRepositoryPort.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Correo eliminado de la matrícula correctamente"));
    }
}
