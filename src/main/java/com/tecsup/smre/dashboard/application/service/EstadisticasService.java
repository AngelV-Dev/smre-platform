package com.tecsup.smre.dashboard.application.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.dashboard.application.dto.response.AlumnoAltoRiesgoResponse;
import com.tecsup.smre.dashboard.application.dto.response.AlumnoRiesgoEstadistica;
import com.tecsup.smre.dashboard.application.dto.response.EstadisticasGeneralesResponse;
import com.tecsup.smre.dashboard.application.dto.response.EstadisticasPorTutorResponse;
import com.tecsup.smre.dashboard.domain.port.in.GetAlumnosAltoRiesgoUseCase;
import com.tecsup.smre.dashboard.domain.port.in.GetEstadisticasPorTutorUseCase;
import com.tecsup.smre.dashboard.domain.port.in.GetEstadisticasUseCase;
import com.tecsup.smre.dashboard.domain.port.out.EstadisticaRepositoryPort;
import com.tecsup.smre.interview.domain.model.NivelRiesgo;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class EstadisticasService implements GetEstadisticasUseCase, GetEstadisticasPorTutorUseCase, GetAlumnosAltoRiesgoUseCase {

    private final EstadisticaRepositoryPort estadisticaRepositoryPort;
    private final StudentRepositoryPort studentRepositoryPort;
    private final EntrevistaJpaRepository entrevistaJpaRepository;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final AssignmentRepositoryPort assignmentRepositoryPort;

    public EstadisticasService(EstadisticaRepositoryPort estadisticaRepositoryPort,
                               StudentRepositoryPort studentRepositoryPort,
                               EntrevistaJpaRepository entrevistaJpaRepository) {
        this(estadisticaRepositoryPort, studentRepositoryPort, entrevistaJpaRepository, null, null);
    }

    @Autowired
    public EstadisticasService(EstadisticaRepositoryPort estadisticaRepositoryPort,
                               StudentRepositoryPort studentRepositoryPort,
                               EntrevistaJpaRepository entrevistaJpaRepository,
                               @Autowired(required = false) PeriodoAcademicoService periodoAcademicoService,
                               @Autowired(required = false) AssignmentRepositoryPort assignmentRepositoryPort) {
        this.estadisticaRepositoryPort = estadisticaRepositoryPort;
        this.studentRepositoryPort = studentRepositoryPort;
        this.entrevistaJpaRepository = entrevistaJpaRepository;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
        this.assignmentRepositoryPort = assignmentRepositoryPort;
    }

    @Override
    public EstadisticasGeneralesResponse obtenerEstadisticasGenerales(String carrera, String ciclo, String periodoParam) {
        String periodo = (periodoParam != null && !periodoParam.isBlank())
                ? periodoAcademicoService.normalizar(periodoParam)
                : periodoAcademicoService.getPeriodoActivo();

        List<Assignment> asignaciones = assignmentRepositoryPort != null ? assignmentRepositoryPort.findAll() : List.of();

        List<Alumno> alumnos = studentRepositoryPort.findAll().stream()
                .filter(al -> al.getEstado() == null || al.getEstado() == com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .filter(al -> periodoAcademicoService.alumnoPerteneceAPeriodo(al, periodo, asignaciones))
                .filter(al -> carrera == null || carrera.isBlank() || carrera.equalsIgnoreCase(al.getCarrera()))
                .filter(al -> ciclo == null || ciclo.isBlank() || (al.getSemestre() != null && al.getSemestre().equalsIgnoreCase(ciclo)))
                .toList();

        long totalAlumnos = alumnos.size();
        long alto = 0;
        long medio = 0;
        long bajo = 0;

        for (Alumno alumno : alumnos) {
            List<EntrevistaEntity> entrevistas = entrevistaJpaRepository.findByAlumnoId(alumno.getId().toString()).stream()
                    .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodo))
                    .toList();
            String nivelRiesgo = "BAJO";
            if (!entrevistas.isEmpty()) {
                EntrevistaEntity latest = entrevistas.get(entrevistas.size() - 1);
                nivelRiesgo = latest.getNivelRiesgo() != null ? latest.getNivelRiesgo().name() : "BAJO";
            }
            if ("ALTO".equalsIgnoreCase(nivelRiesgo)) {
                alto++;
            } else if ("MEDIO".equalsIgnoreCase(nivelRiesgo)) {
                medio++;
            } else {
                bajo++;
            }
        }

        double pctAlto = totalAlumnos > 0 ? (double) alto * 100 / totalAlumnos : 0.0;
        double pctMedio = totalAlumnos > 0 ? (double) medio * 100 / totalAlumnos : 0.0;
        double pctBajo = totalAlumnos > 0 ? (double) bajo * 100 / totalAlumnos : 0.0;

        long asignacionesPeriodo = asignaciones.stream()
                .filter(asg -> periodoAcademicoService.sonEquivalentes(asg.getPeriodo(), periodo))
                .count();

        long entrevistasPeriodo = entrevistaJpaRepository.findAll().stream()
                .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodo))
                .count();

        return EstadisticasGeneralesResponse.builder()
                .totalTutoresActivos(estadisticaRepositoryPort.contarTutoresActivos())
                .totalAsignaciones(asignacionesPeriodo)
                .totalEntrevistasProgramadas(entrevistasPeriodo)
                .porcentajeAlto(pctAlto)
                .porcentajeMedio(pctMedio)
                .porcentajeBajo(pctBajo)
                .build();
    }

    @Override
    public List<EstadisticasPorTutorResponse> obtenerEntrevistasPorTutor(String periodoParam) {
        String periodo = (periodoParam != null && !periodoParam.isBlank())
                ? periodoAcademicoService.normalizar(periodoParam)
                : periodoAcademicoService.getPeriodoActivo();

        List<EntrevistaEntity> todas = entrevistaJpaRepository.findAll();
        Map<String, List<EntrevistaEntity>> porTutor = todas.stream()
                .filter(e -> e.getTutorId() != null)
                .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodo))
                .collect(Collectors.groupingBy(EntrevistaEntity::getTutorId));

        return porTutor.entrySet().stream()
                .map(entry -> {
                    List<EntrevistaEntity> entrevistas = entry.getValue();
                    String tutorNombre = entrevistas.get(0).getTutorNombre();
                    Long tutorId;
                    try {
                        tutorId = Long.valueOf(entry.getKey());
                    } catch (NumberFormatException ex) {
                        tutorId = null;
                    }
                    return EstadisticasPorTutorResponse.builder()
                            .tutorId(tutorId)
                            .tutorNombre(tutorNombre)
                            .cantidadEntrevistas((long) entrevistas.size())
                            .build();
                })
                .sorted(Comparator.comparing(EstadisticasPorTutorResponse::getTutorNombre, Comparator.nullsLast(String::compareToIgnoreCase)))
                .collect(Collectors.toList());
    }

    @Override
    public List<AlumnoAltoRiesgoResponse> obtenerAlumnosAltoRiesgo(String periodoParam) {
        String periodo = (periodoParam != null && !periodoParam.isBlank())
                ? periodoAcademicoService.normalizar(periodoParam)
                : periodoAcademicoService.getPeriodoActivo();

        List<Assignment> asignaciones = assignmentRepositoryPort != null ? assignmentRepositoryPort.findAll() : List.of();

        List<Alumno> alumnosPeriodo = studentRepositoryPort.findAll().stream()
                .filter(al -> al.getEstado() == null || al.getEstado() == com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .filter(al -> periodoAcademicoService.alumnoPerteneceAPeriodo(al, periodo, asignaciones))
                .toList();

        Set<String> alumnoIdsPeriodo = alumnosPeriodo.stream()
                .map(a -> a.getId().toString())
                .collect(Collectors.toSet());

        return entrevistaJpaRepository.findAll().stream()
                .filter(e -> e.getAlumnoId() != null && alumnoIdsPeriodo.contains(e.getAlumnoId()))
                .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodo))
                .collect(Collectors.groupingBy(EntrevistaEntity::getAlumnoId))
                .values().stream()
                .map(entrevistas -> entrevistas.stream()
                        .max(Comparator.comparing(EntrevistaEntity::getFecha))
                        .orElse(null))
                .filter(e -> e != null && e.getNivelRiesgo() == NivelRiesgo.ALTO)
                .map(e -> AlumnoAltoRiesgoResponse.builder()
                        .alumnoId(Long.valueOf(e.getAlumnoId()))
                        .alumnoNombre(e.getAlumnoNombre() + " " + e.getAlumnoApellido())
                        .nivelRiesgo(e.getNivelRiesgo().name())
                        .tutorAsignado(e.getTutorNombre())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<AlumnoRiesgoEstadistica> obtenerAlumnosRiesgo(String periodoParam) {
        String periodo = (periodoParam != null && !periodoParam.isBlank())
                ? periodoAcademicoService.normalizar(periodoParam)
                : periodoAcademicoService.getPeriodoActivo();

        List<Assignment> asignaciones = assignmentRepositoryPort != null ? assignmentRepositoryPort.findAll() : List.of();

        List<Alumno> alumnos = studentRepositoryPort.findAll().stream()
                .filter(al -> al.getEstado() == null || al.getEstado() == com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .filter(al -> periodoAcademicoService.alumnoPerteneceAPeriodo(al, periodo, asignaciones))
                .toList();

        return alumnos.stream().map(alumno -> {
            List<EntrevistaEntity> entrevistas = entrevistaJpaRepository.findByAlumnoId(alumno.getId().toString()).stream()
                    .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodo))
                    .sorted(Comparator.comparing(EntrevistaEntity::getFecha))
                    .toList();

            String nivelRiesgo = "BAJO";
            if (!entrevistas.isEmpty()) {
                EntrevistaEntity latest = entrevistas.get(entrevistas.size() - 1);
                nivelRiesgo = latest.getNivelRiesgo() != null ? latest.getNivelRiesgo().name() : "BAJO";
            }
            return AlumnoRiesgoEstadistica.builder()
                    .carrera(alumno.getCarrera())
                    .semestre(alumno.getSemestre())
                    .grupo(alumno.getGrupo())
                    .nivelRiesgo(nivelRiesgo)
                    .build();
        }).collect(Collectors.toList());
    }
}