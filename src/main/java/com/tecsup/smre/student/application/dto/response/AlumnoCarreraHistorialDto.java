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
public class AlumnoCarreraHistorialDto {
    private Long id;
    private Long alumnoId;
    private String carrera;
    private String carreraAnterior;
    private String ciclo;
    private LocalDateTime fechaRegistro;
    private String motivo;
}
