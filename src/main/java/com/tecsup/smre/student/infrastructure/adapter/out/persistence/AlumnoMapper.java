package com.tecsup.smre.student.infrastructure.adapter.out.persistence;

import com.tecsup.smre.student.domain.model.Alumno;

public class AlumnoMapper {

    public static Alumno toDomain(AlumnoEntity entity) {
        if (entity == null) return null;
        return Alumno.builder()
                .id(entity.getId())
                .codigo(entity.getCodigo())
                .nombre(entity.getNombre())
                .apellido(entity.getApellido())
                .email(entity.getEmail())
                .carrera(entity.getCarrera())
                .semestre(entity.getSemestre())
                .grupo(entity.getGrupo())
                .edad(entity.getEdad())
                .tutorId(entity.getTutorId())
                .carreraReal(entity.getCarreraReal())
                .carreraTutoria(entity.getCarreraTutoria())
                .cicloTutoria(entity.getCicloTutoria())
                .seccionTutoria(entity.getSeccionTutoria())
                .estado(entity.getEstado() != null ? entity.getEstado() : com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();
    }

    public static AlumnoEntity toEntity(Alumno domain) {
        if (domain == null) return null;
        return AlumnoEntity.builder()
                .id(domain.getId())
                .codigo(domain.getCodigo())
                .nombre(domain.getNombre())
                .apellido(domain.getApellido())
                .email(domain.getEmail())
                .carrera(domain.getCarrera())
                .semestre(domain.getSemestre())
                .grupo(domain.getGrupo())
                .edad(domain.getEdad())
                .tutorId(domain.getTutorId())
                .carreraReal(domain.getCarreraReal())
                .carreraTutoria(domain.getCarreraTutoria())
                .cicloTutoria(domain.getCicloTutoria())
                .seccionTutoria(domain.getSeccionTutoria())
                .estado(domain.getEstado() != null ? domain.getEstado() : com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();
    }
}