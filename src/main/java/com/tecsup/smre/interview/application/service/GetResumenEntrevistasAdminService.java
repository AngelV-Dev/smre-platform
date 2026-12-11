package com.tecsup.smre.interview.application.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.infrastructure.adapter.out.persistence.JpaUsuarioRepository;
import com.tecsup.smre.auth.infrastructure.adapter.out.persistence.UsuarioEntity;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.interview.application.dto.response.AlumnoResumenDto;
import com.tecsup.smre.interview.application.dto.response.GrupoEntrevistasDto;
import com.tecsup.smre.interview.application.dto.response.ResumenEntrevistasResponseDto;
import com.tecsup.smre.interview.application.port.in.GetResumenEntrevistasAdminUseCase;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;

import java.util.*;
import java.util.stream.Collectors;

public class GetResumenEntrevistasAdminService implements GetResumenEntrevistasAdminUseCase {

    private static final String SIN_TUTOR = "Sin tutor asignado";

    private final StudentRepositoryPort studentRepositoryPort;
    private final EntrevistaJpaRepository entrevistaJpaRepository;
    private final AssignmentRepositoryPort assignmentRepositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;
    private final JpaUsuarioRepository jpaUsuarioRepository;
    private final PeriodoAcademicoService periodoAcademicoService;

    public GetResumenEntrevistasAdminService(StudentRepositoryPort studentRepositoryPort,
                                             EntrevistaJpaRepository entrevistaJpaRepository,
                                             AssignmentRepositoryPort assignmentRepositoryPort,
                                             TutorRepositoryPort tutorRepositoryPort,
                                             JpaUsuarioRepository jpaUsuarioRepository,
                                             PeriodoAcademicoService periodoAcademicoService) {
        this.studentRepositoryPort = studentRepositoryPort;
        this.entrevistaJpaRepository = entrevistaJpaRepository;
        this.assignmentRepositoryPort = assignmentRepositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.jpaUsuarioRepository = jpaUsuarioRepository;
        this.periodoAcademicoService = periodoAcademicoService;
    }

    @Override
    public ResumenEntrevistasResponseDto execute(String agruparPorParam) {
        return execute(agruparPorParam, null);
    }

    @Override
    public ResumenEntrevistasResponseDto execute(String agruparPorParam, String periodoFiltro) {
        String agruparPor = (agruparPorParam == null || agruparPorParam.isBlank()) ? "tutor" : agruparPorParam.trim().toLowerCase();
        if (!agruparPor.equals("tutor") && !agruparPor.equals("carrera")) {
            throw new BadRequestException("El parámetro agruparPor solo permite 'tutor' o 'carrera'");
        }

        String periodoDeseado = (periodoFiltro != null && !periodoFiltro.isBlank())
                ? periodoAcademicoService.normalizar(periodoFiltro)
                : periodoAcademicoService.getPeriodoActual();

        List<Assignment> asignaciones = assignmentRepositoryPort.findAll();
        List<Alumno> alumnos = studentRepositoryPort.findAll();

        // Filtrar alumnos por el periodo deseado con la regla unificada
        List<Alumno> alumnosFiltrados = alumnos.stream()
                .filter(a -> coincidePeriodo(a, periodoDeseado, asignaciones))
                .toList();

        List<EntrevistaEntity> todasEntrevistas = entrevistaJpaRepository.findAllByOrderByFechaDesc();

        Map<String, List<EntrevistaEntity>> entrevistasPorAlumno = todasEntrevistas.stream()
                .collect(Collectors.groupingBy(EntrevistaEntity::getAlumnoId));

        List<Tutor> todosLosTutores = tutorRepositoryPort.findAll();
        Map<Long, Tutor> tutorPorId = todosLosTutores.stream()
                .collect(Collectors.toMap(Tutor::getId, t -> t));

        List<AlumnoResumenDto> alumnosResumen = alumnosFiltrados.stream()
                .map(alumno -> buildAlumnoResumen(alumno, entrevistasPorAlumno, tutorPorId, asignaciones))
                .collect(Collectors.toList());

        List<GrupoEntrevistasDto> grupos;
        if ("carrera".equals(agruparPor)) {
            grupos = agruparPorCarrera(alumnosResumen);
        } else {
            grupos = agruparPorTutor(alumnosResumen);
        }

        return ResumenEntrevistasResponseDto.builder()
                .agruparPor(agruparPor)
                .grupos(grupos)
                .build();
    }

    /**
     * Regla unificada de periodo para un alumno:
     * 1. Si alumno.semestre coincide directamente (normalizado) con periodoDeseado -> true.
     * 2. Si alumno.semestre es un ciclo corto (ej. "3") o nulo, busca si alguna asignación
     *    del alumno (por carrera/grupo/tutor) corresponde al periodoDeseado.
     */
    private boolean coincidePeriodo(Alumno alumno, String periodoDeseado, List<Assignment> asignaciones) {
        String sem = alumno.getSemestre();
        if (sem != null && periodoAcademicoService.sonEquivalentes(sem, periodoDeseado)) {
            return true;
        }

        // Si el semestre tiene formato de año (ej 2024-1, 2025-1) y no coincide, NO pertenece a este periodo
        String normSem = periodoAcademicoService.normalizar(sem);
        if (normSem.matches("^\\d{4}-I{1,2}$")) {
            return false;
        }

        // Fallback: coincidencia por asignación
        return asignaciones.stream().anyMatch(asg ->
                periodoAcademicoService.sonEquivalentes(asg.getPeriodo(), periodoDeseado) &&
                (alumno.getCarrera() != null && alumno.getCarrera().equalsIgnoreCase(asg.getEspecialidad())) &&
                (alumno.getGrupo() != null && alumno.getGrupo().equalsIgnoreCase(asg.getGrupo())) &&
                (sem == null || sem.equalsIgnoreCase(asg.getCiclo()))
        );
    }

    private AlumnoResumenDto buildAlumnoResumen(Alumno alumno,
                                                 Map<String, List<EntrevistaEntity>> entrevistasPorAlumno,
                                                 Map<Long, Tutor> tutorPorId,
                                                 List<Assignment> asignaciones) {
        String alumnoIdStr = String.valueOf(alumno.getId());
        List<EntrevistaEntity> entrevistasAlumno = entrevistasPorAlumno.getOrDefault(alumnoIdStr, Collections.emptyList());

        String ultimoNivel = entrevistasAlumno.isEmpty()
                ? "SIN EVALUAR"
                : entrevistasAlumno.get(0).getNivelRiesgo() != null
                    ? entrevistasAlumno.get(0).getNivelRiesgo().name()
                    : "SIN EVALUAR";

        var fechaUltima = entrevistasAlumno.isEmpty() ? null : entrevistasAlumno.get(0).getFecha();

        String tutorNombre = resolverNombreTutor(alumno, tutorPorId, asignaciones);

        return AlumnoResumenDto.builder()
                .id(alumno.getId())
                .codigo(alumno.getCodigo())
                .nombre(alumno.getNombre())
                .apellido(alumno.getApellido())
                .carrera(alumno.getCarrera())
                .semestre(alumno.getSemestre())
                .grupo(alumno.getGrupo())
                .tutorId(alumno.getTutorId())
                .tutorNombre(tutorNombre)
                .ultimoNivelRiesgo(ultimoNivel)
                .totalEntrevistas(entrevistasAlumno.size())
                .fechaUltimaEntrevista(fechaUltima)
                .build();
    }

    private String resolverNombreTutor(Alumno alumno,
                                        Map<Long, Tutor> tutorPorId,
                                        List<Assignment> asignaciones) {
        if (alumno.getTutorId() != null) {
            Tutor tutor = tutorPorId.get(alumno.getTutorId());
            if (tutor != null) {
                return nombreCompleto(tutor.getNombre(), tutor.getApellido());
            }
            Optional<UsuarioEntity> usuario = jpaUsuarioRepository.findById(alumno.getTutorId());
            if (usuario.isPresent()) {
                return usuario.get().getNombre();
            }
            return "Tutor no registrado (id " + alumno.getTutorId() + ")";
        }

        String carrera = alumno.getCarrera();
        String semestre = alumno.getSemestre();
        String grupo = alumno.getGrupo();

        Optional<Assignment> asgOpt = asignaciones.stream()
                .filter(a -> (semestre == null || periodoAcademicoService.sonEquivalentes(semestre, a.getPeriodo()) || semestre.equalsIgnoreCase(a.getCiclo()))
                          && carrera != null && carrera.equalsIgnoreCase(a.getEspecialidad())
                          && grupo != null && grupo.equalsIgnoreCase(a.getGrupo()))
                .findFirst();

        if (asgOpt.isPresent()) {
            Assignment asg = asgOpt.get();
            if (asg.getTutorId() != null) {
                Tutor tutor = tutorPorId.get(asg.getTutorId());
                if (tutor != null) {
                    return nombreCompleto(tutor.getNombre(), tutor.getApellido());
                }
                if (asg.getTutorNombre() != null && !asg.getTutorNombre().isBlank()) {
                    return asg.getTutorNombre();
                }
                return "Tutor no registrado (id " + asg.getTutorId() + ")";
            }
            if (asg.getTutorNombre() != null && !asg.getTutorNombre().isBlank()) {
                return asg.getTutorNombre();
            }
        }

        return SIN_TUTOR;
    }

    private List<GrupoEntrevistasDto> agruparPorTutor(List<AlumnoResumenDto> alumnos) {
        Map<String, List<AlumnoResumenDto>> porTutor = alumnos.stream()
                .collect(Collectors.groupingBy(AlumnoResumenDto::getTutorNombre));

        List<String> tutorKeys = new ArrayList<>(porTutor.keySet());
        tutorKeys.sort(String.CASE_INSENSITIVE_ORDER);

        List<GrupoEntrevistasDto> resultado = new ArrayList<>();
        GrupoEntrevistasDto sinTutorGrupo = null;

        for (String tutorNombre : tutorKeys) {
            List<AlumnoResumenDto> lista = porTutor.get(tutorNombre);
            lista.sort(Comparator.comparing(AlumnoResumenDto::getApellido, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(AlumnoResumenDto::getNombre, String.CASE_INSENSITIVE_ORDER));
            GrupoEntrevistasDto grupo = crearGrupoDto(tutorNombre, lista);
            if (SIN_TUTOR.equals(tutorNombre)) {
                sinTutorGrupo = grupo;
            } else {
                resultado.add(grupo);
            }
        }

        if (sinTutorGrupo != null) {
            resultado.add(sinTutorGrupo);
        }

        return resultado;
    }

    private List<GrupoEntrevistasDto> agruparPorCarrera(List<AlumnoResumenDto> alumnos) {
        Map<String, List<AlumnoResumenDto>> porCarrera = alumnos.stream()
                .collect(Collectors.groupingBy(a -> (a.getCarrera() == null || a.getCarrera().isBlank())
                        ? "Sin carrera asignada"
                        : a.getCarrera()));

        List<String> carreraKeys = new ArrayList<>(porCarrera.keySet());
        carreraKeys.sort(String.CASE_INSENSITIVE_ORDER);

        List<GrupoEntrevistasDto> resultado = new ArrayList<>();
        GrupoEntrevistasDto sinCarreraGrupo = null;

        for (String carrera : carreraKeys) {
            List<AlumnoResumenDto> lista = porCarrera.get(carrera);
            lista.sort(Comparator.comparing(AlumnoResumenDto::getApellido, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(AlumnoResumenDto::getNombre, String.CASE_INSENSITIVE_ORDER));
            GrupoEntrevistasDto grupo = crearGrupoDto(carrera, lista);
            if ("Sin carrera asignada".equalsIgnoreCase(carrera)) {
                sinCarreraGrupo = grupo;
            } else {
                resultado.add(grupo);
            }
        }

        if (sinCarreraGrupo != null) {
            resultado.add(sinCarreraGrupo);
        }

        return resultado;
    }

    private GrupoEntrevistasDto crearGrupoDto(String nombre, List<AlumnoResumenDto> alumnosGrupo) {
        int total = alumnosGrupo.size();
        int evaluados = (int) alumnosGrupo.stream()
                .filter(a -> a.getTotalEntrevistas() != null && a.getTotalEntrevistas() > 0)
                .count();

        return GrupoEntrevistasDto.builder()
                .nombre(nombre)
                .totalAlumnos(total)
                .evaluados(evaluados)
                .alumnos(alumnosGrupo)
                .build();
    }

    private String nombreCompleto(String nombre, String apellido) {
        if (apellido == null || apellido.isBlank()) return nombre;
        return nombre + " " + apellido;
    }
}