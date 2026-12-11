package com.tecsup.smre.user.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorPeriodoLog {
    private Long id;
    private Long tutorId;
    private String tutorEmail;
    private String tutorNombre;
    private String periodo;
    private String accion;
    private String realizadoPor;
    private LocalDateTime fecha;
    private String detalle;
}
