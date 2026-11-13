package com.tecsup.smre.student.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlumnoAuditLogDto {
    private Long id;
    private Long alumnoId;
    private String modificadoPorEmail;
    private String modificadoPorNombre;
    private LocalDateTime fechaModificacion;
    private String detalleCambios;
}
