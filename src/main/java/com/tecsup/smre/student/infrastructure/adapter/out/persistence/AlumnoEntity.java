package com.tecsup.smre.student.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "alumnos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlumnoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellido;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String carrera;

    @Column(nullable = false)
    private String semestre;  // Ej: "2026-1"

    @Column(nullable = false, length = 50)
    private String grupo;     // Ej: "A", "B", "C", "Especial"

    @Column
    private Integer edad;

    @Column(name = "tutor_id")
    private Long tutorId;

    @Column(name = "carrera_real")
    private String carreraReal;

    @Column(name = "carrera_tutoria")
    private String carreraTutoria;

    @Column(name = "ciclo_tutoria", length = 20)
    private String cicloTutoria;

    @Column(name = "seccion_tutoria", length = 20)
    private String seccionTutoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private com.tecsup.smre.student.domain.model.EstadoAlumno estado = com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO;

    @PrePersist
    public void prePersist() {
        if (estado == null) {
            estado = com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO;
        }
    }
}