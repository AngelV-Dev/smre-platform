package com.tecsup.smre.assignment.application.service;

import com.tecsup.smre.assignment.application.dto.request.AssignmentRequest;
import com.tecsup.smre.assignment.application.dto.request.SincronizarAsignacionesRequest;
import com.tecsup.smre.assignment.application.dto.response.AssignmentResponse;
import com.tecsup.smre.assignment.application.dto.response.SincronizarAsignacionesResponse;
import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.in.CrearAsignacionUseCase;
import com.tecsup.smre.assignment.domain.port.in.EliminarAsignacionUseCase;
import com.tecsup.smre.assignment.domain.port.in.ListarAsignacionesUseCase;
import com.tecsup.smre.assignment.domain.port.in.SincronizarAsignacionesTutorUseCase;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AsignacionService implements
        CrearAsignacionUseCase,
        ListarAsignacionesUseCase,
        EliminarAsignacionUseCase,
        SincronizarAsignacionesTutorUseCase {

    private final AssignmentRepositoryPort repositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final StudentRepositoryPort studentRepositoryPort;
    private final EntrevistaJpaRepository entrevistaJpaRepository;
    private final TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort;

    public AsignacionService(AssignmentRepositoryPort repositoryPort, TutorRepositoryPort tutorRepositoryPort) {
        this(repositoryPort, tutorRepositoryPort, null, null, null, null, null);
    }

    public AsignacionService(AssignmentRepositoryPort repositoryPort,
                             TutorRepositoryPort tutorRepositoryPort,
                             PeriodoAcademicoService periodoAcademicoService) {
        this(repositoryPort, tutorRepositoryPort, periodoAcademicoService, null, null, null, null);
    }

    public AsignacionService(AssignmentRepositoryPort repositoryPort,
                             TutorRepositoryPort tutorRepositoryPort,
                             PeriodoAcademicoService periodoAcademicoService,
                             UsuarioRepositoryPort usuarioRepositoryPort,
                             StudentRepositoryPort studentRepositoryPort,
                             EntrevistaJpaRepository entrevistaJpaRepository) {
        this(repositoryPort, tutorRepositoryPort, periodoAcademicoService, usuarioRepositoryPort,
                studentRepositoryPort, entrevistaJpaRepository, null);
    }

    @Autowired
    public AsignacionService(AssignmentRepositoryPort repositoryPort,
                             TutorRepositoryPort tutorRepositoryPort,
                             @Autowired(required = false) PeriodoAcademicoService periodoAcademicoService,
                             @Autowired(required = false) UsuarioRepositoryPort usuarioRepositoryPort,
                             @Autowired(required = false) StudentRepositoryPort studentRepositoryPort,
                             @Autowired(required = false) EntrevistaJpaRepository entrevistaJpaRepository,
                             @Autowired(required = false) TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort) {
        this.repositoryPort = repositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.studentRepositoryPort = studentRepositoryPort;
        this.entrevistaJpaRepository = entrevistaJpaRepository;
        this.tutorPeriodoRepositoryPort = tutorPeriodoRepositoryPort;
    }

    @Override
    public AssignmentResponse crear(AssignmentRequest request) {
        Tutor tutor = tutorRepositoryPort.findById(request.getTutorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el tutor con id: " + request.getTutorId()));

        String periodoNormalizado = periodoAcademicoService.normalizar(request.getPeriodo());
        validarTutorHabilitadoEnPeriodo(tutor, periodoNormalizado);
        String grupoNorm = request.getGrupo() != null ? request.getGrupo().trim().toUpperCase() : "";
        String seccionesNorm = (request.getSecciones() != null && !request.getSecciones().isBlank())
                ? request.getSecciones().trim().toUpperCase()
                : grupoNorm;

        Long usuarioId = resolverUsuarioId(tutor.getEmail());
        validarSinConflicto(periodoNormalizado, request.getEspecialidad(), request.getCiclo(), grupoNorm,
                tutor.getId(), usuarioId, repositoryPort.findAll());

        Assignment assignment = Assignment.builder()
                .tutorId(request.getTutorId())
                .tutorNombre(tutor.getNombre() + " " + tutor.getApellido())
                .periodo(periodoNormalizado)
                .especialidad(request.getEspecialidad().trim())
                .ciclo(request.getCiclo().trim())
                .grupo(grupoNorm)
                .secciones(seccionesNorm)
                .build();

        Assignment saved = repositoryPort.save(assignment);
        return mapToResponse(saved);
    }

    @Override
    public List<AssignmentResponse> listarPorPeriodo(String periodo) {
        return repositoryPort.findAll().stream()
                .filter(a -> periodoAcademicoService.sonEquivalentes(a.getPeriodo(), periodo))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<AssignmentResponse> listarTodo() {
        return repositoryPort.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<AssignmentResponse> listarPorTutorYPeriodoActivo(Long tutorId) {
        Tutor tutor = tutorRepositoryPort.findById(tutorId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el tutor con id: " + tutorId));
        Long usuarioId = resolverUsuarioId(tutor.getEmail());
        String periodoActivo = periodoAcademicoService.getPeriodoActivo();
        validarTutorHabilitadoEnPeriodo(tutor, periodoActivo);

        return repositoryPort.findAll().stream()
                .filter(a -> periodoAcademicoService.sonEquivalentes(a.getPeriodo(), periodoActivo))
                .filter(a -> esDelTutor(a, tutor.getId(), usuarioId))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SincronizarAsignacionesResponse sincronizarTutor(Long tutorId, SincronizarAsignacionesRequest request) {
        Tutor tutor = tutorRepositoryPort.findById(tutorId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el tutor con id: " + tutorId));
        Long usuarioId = resolverUsuarioId(tutor.getEmail());
        String periodoActivo = periodoAcademicoService.getPeriodoActivo();
        validarTutorHabilitadoEnPeriodo(tutor, periodoActivo);

        List<SincronizarAsignacionesRequest.ItemAsignacion> items = request != null && request.getItems() != null
                ? request.getItems()
                : List.of();

        List<Assignment> todas = repositoryPort.findAll();

        // 1. Validar conflictos con otros tutores en el periodo activo
        for (SincronizarAsignacionesRequest.ItemAsignacion item : items) {
            validarSinConflicto(periodoActivo, item.getEspecialidad(), item.getCiclo(), item.getGrupo(),
                    tutor.getId(), usuarioId, todas);
        }

        // 2. Filtrar asignaciones actuales del tutor SOLO en el periodo activo (nunca tocar periodos anteriores)
        List<Assignment> actualesTutorPeriodo = todas.stream()
                .filter(a -> periodoAcademicoService.sonEquivalentes(a.getPeriodo(), periodoActivo))
                .filter(a -> esDelTutor(a, tutor.getId(), usuarioId))
                .toList();

        List<Assignment> aEliminar = actualesTutorPeriodo.stream()
                .filter(asg -> items.stream().noneMatch(item -> coincideItem(asg, item, periodoActivo)))
                .toList();

        // 3. Verificar si alguna asignación a eliminar ya tiene entrevistas registradas en el periodo activo
        if ((request == null || !request.isConfirmarConEntrevistas()) && !aEliminar.isEmpty()) {
            List<String> gruposConEntrevistas = detectarGruposConEntrevistas(aEliminar, tutor.getId(), usuarioId, periodoActivo);
            if (!gruposConEntrevistas.isEmpty()) {
                return SincronizarAsignacionesResponse.builder()
                        .confirmacionRequerida(true)
                        .advertencia("Este tutor ya tiene entrevistas registradas en el periodo " + periodoActivo +
                                " para: " + String.join("; ", gruposConEntrevistas) +
                                ". ¿Deseas confirmar la eliminación de estas asignaciones?")
                        .asignaciones(actualesTutorPeriodo.stream().map(this::mapToResponse).toList())
                        .build();
            }
        }

        // 4. Aplicar cambios: eliminar desmarcadas del periodo activo y crear nuevas
        for (Assignment asg : aEliminar) {
            repositoryPort.deleteById(asg.getId());
        }

        String tutorNombreCompleto = (tutor.getNombre() + " " + (tutor.getApellido() != null ? tutor.getApellido() : "")).trim();
        for (SincronizarAsignacionesRequest.ItemAsignacion item : items) {
            boolean yaExiste = actualesTutorPeriodo.stream()
                    .anyMatch(asg -> coincideItem(asg, item, periodoActivo));
            if (!yaExiste) {
                String grupoNorm = item.getGrupo().trim().toUpperCase();
                repositoryPort.save(Assignment.builder()
                        .tutorId(tutor.getId())
                        .tutorNombre(tutorNombreCompleto)
                        .periodo(periodoActivo)
                        .especialidad(item.getEspecialidad().trim())
                        .ciclo(item.getCiclo().trim())
                        .grupo(grupoNorm)
                        .secciones(grupoNorm)
                        .build());
            }
        }

        List<AssignmentResponse> actualizadas = listarPorTutorYPeriodoActivo(tutor.getId());
        return SincronizarAsignacionesResponse.builder()
                .confirmacionRequerida(false)
                .asignaciones(actualizadas)
                .build();
    }

    @Override
    public void eliminar(Long id) {
        repositoryPort.deleteById(id);
    }

    private void validarTutorHabilitadoEnPeriodo(Tutor tutor, String periodo) {
        if (tutorPeriodoRepositoryPort == null || tutor == null) return;
        if (tutor.getRol() == com.tecsup.smre.auth.domain.model.Role.ADMIN) return;
        String periodoNorm = periodoAcademicoService.normalizar(periodo);
        boolean habilitado = tutorPeriodoRepositoryPort.findByTutorId(tutor.getId()).stream()
                .anyMatch(tp -> tp.isHabilitado() && periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoNorm));
        if (!habilitado) {
            String nombre = ((tutor.getNombre() != null ? tutor.getNombre() : "") + " " +
                    (tutor.getApellido() != null ? tutor.getApellido() : "")).trim();
            throw new BadRequestException("El tutor " + nombre + " no está habilitado en el periodo " + periodoNorm +
                    ". Habilítalo primero en Lista de Tutores.");
        }
    }

    private Long resolverUsuarioId(String email) {
        if (usuarioRepositoryPort == null || email == null) return null;
        return usuarioRepositoryPort.findByEmail(email).map(Usuario::getId).orElse(null);
    }

    private boolean esDelTutor(Assignment asg, Long tutorEntityId, Long usuarioId) {
        if (asg.getTutorId() == null) return false;
        return (tutorEntityId != null && asg.getTutorId().equals(tutorEntityId))
                || (usuarioId != null && asg.getTutorId().equals(usuarioId));
    }

    private boolean coincideItem(Assignment asg, SincronizarAsignacionesRequest.ItemAsignacion item, String periodoActivo) {
        return asg.getEspecialidad() != null
                && asg.getEspecialidad().trim().equalsIgnoreCase(item.getEspecialidad().trim())
                && periodoAcademicoService.coincideCiclo(asg.getCiclo(), item.getCiclo(), periodoActivo)
                && asg.getGrupo() != null
                && asg.getGrupo().trim().equalsIgnoreCase(item.getGrupo().trim());
    }

    private void validarSinConflicto(String periodo, String especialidad, String ciclo, String grupo,
                                     Long tutorEntityId, Long usuarioId, List<Assignment> todas) {
        for (Assignment existente : todas) {
            if (!periodoAcademicoService.sonEquivalentes(existente.getPeriodo(), periodo)) continue;
            if (existente.getEspecialidad() == null || !existente.getEspecialidad().trim().equalsIgnoreCase(especialidad.trim())) continue;
            if (!periodoAcademicoService.coincideCiclo(existente.getCiclo(), ciclo, periodo)) continue;
            if (existente.getGrupo() == null || !existente.getGrupo().trim().equalsIgnoreCase(grupo.trim())) continue;

            if (!esDelTutor(existente, tutorEntityId, usuarioId)) {
                String nombreOtro = existente.getTutorNombre() != null && !existente.getTutorNombre().isBlank()
                        ? existente.getTutorNombre()
                        : "ID " + existente.getTutorId();
                throw new BadRequestException(String.format(
                        "La sección %s (Ciclo %s) de %s en el periodo %s ya está asignada al tutor %s.",
                        grupo.trim().toUpperCase(), ciclo.trim(), especialidad.trim(), periodo, nombreOtro));
            }
        }
    }

    private List<String> detectarGruposConEntrevistas(List<Assignment> aEliminar, Long tutorEntityId, Long usuarioId, String periodoActivo) {
        if (entrevistaJpaRepository == null || studentRepositoryPort == null) {
            return List.of();
        }
        List<Alumno> alumnos = studentRepositoryPort.findAll();
        List<EntrevistaEntity> entrevistasPeriodo = entrevistaJpaRepository.findAll().stream()
                .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodoActivo))
                .filter(e -> e.getTutorId() != null &&
                        ((tutorEntityId != null && e.getTutorId().equals(tutorEntityId.toString()))
                                || (usuarioId != null && e.getTutorId().equals(usuarioId.toString()))))
                .toList();

        if (entrevistasPeriodo.isEmpty()) {
            return List.of();
        }

        Set<String> alumnoIdsConEntrevista = entrevistasPeriodo.stream()
                .map(EntrevistaEntity::getAlumnoId)
                .collect(Collectors.toSet());

        List<String> afectados = new ArrayList<>();
        for (Assignment asg : aEliminar) {
            boolean tiene = alumnos.stream()
                    .filter(al -> al.getId() != null && alumnoIdsConEntrevista.contains(al.getId().toString()))
                    .anyMatch(al -> periodoAcademicoService.coincideAlumnoConAsignacion(al, asg, periodoActivo));
            if (tiene) {
                afectados.add(asg.getEspecialidad() + " - Ciclo " + asg.getCiclo() + " - Sección " + asg.getGrupo());
            }
        }
        return afectados;
    }

    private AssignmentResponse mapToResponse(Assignment assignment) {
        return AssignmentResponse.builder()
                .id(assignment.getId())
                .tutorId(assignment.getTutorId())
                .tutorNombre(assignment.getTutorNombre())
                .periodo(assignment.getPeriodo())
                .especialidad(assignment.getEspecialidad())
                .ciclo(assignment.getCiclo())
                .grupo(assignment.getGrupo())
                .secciones(assignment.getSecciones())
                .build();
    }
}
