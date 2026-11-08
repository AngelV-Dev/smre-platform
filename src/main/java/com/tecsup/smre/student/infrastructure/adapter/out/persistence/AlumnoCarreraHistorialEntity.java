package com.tecsup.smre.student.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "alumno_carreras_historial")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlumnoCarreraHistorialEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "alumno_id", nullable = false)
    private Long alumnoId;

    @Column(nullable = false, length = 255)
    private String carrera;

    @Column(name = "carrera_anterior", length = 255)
    private String carreraAnterior;

    @Column(nullable = false, length = 50)
    private String ciclo; // Semestre o ciclo en el que estuvo en dicha carrera

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(length = 255)
    private String motivo; // Ej. "Carga Masiva CSV", "Corrección manual", "Registro inicial"
}
