package com.tecsup.smre.student.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.assignment.infrastructure.persistence.entity.AsignacionEntity;
import com.tecsup.smre.assignment.infrastructure.persistence.repository.AsignacionJpaRepository;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.exception.ConflictException;
import com.tecsup.smre.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.application.dto.request.CorregirAlumnoRequest;
import com.tecsup.smre.student.application.dto.request.CrearAlumnoEspecialRequest;
import com.tecsup.smre.student.application.dto.request.StudentRequest;
import com.tecsup.smre.student.application.dto.response.AlumnoAuditLogDto;
import com.tecsup.smre.student.application.dto.response.AlumnoCarreraHistorialDto;
import com.tecsup.smre.student.application.dto.response.StudentResponse;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.in.ManageStudentUseCase;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoAuditLogEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoCarreraHistorialEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoAuditLogRepository;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class StudentService implements ManageStudentUseCase {

    private final StudentRepositoryPort studentRepositoryPort;
    private final JpaAlumnoCarreraHistorialRepository carreraHistorialRepository;
    private final JpaAlumnoAuditLogRepository auditLogRepository;
    private final EntrevistaJpaRepository entrevistaJpaRepository;
    private final AsignacionJpaRepository asignacionJpaRepository;
    private final JpaTutorRepository jpaTutorRepository;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final AssignmentRepositoryPort assignmentRepositoryPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort;

    public StudentService(StudentRepositoryPort studentRepositoryPort) {
        this(studentRepositoryPort, null, null, null, null, null, null, null, null, null);
    }

    public StudentService(StudentRepositoryPort studentRepositoryPort,
                          JpaAlumnoCarreraHistorialRepository carreraHistorialRepository,
                          JpaAlumnoAuditLogRepository auditLogRepository) {
        this(studentRepositoryPort, carreraHistorialRepository, auditLogRepository, null, null, null, null, null, null, null);
    }

    public StudentService(StudentRepositoryPort studentRepositoryPort,
                          JpaAlumnoCarreraHistorialRepository carreraHistorialRepository,
                          JpaAlumnoAuditLogRepository auditLogRepository,
                          EntrevistaJpaRepository entrevistaJpaRepository,
                          AsignacionJpaRepository asignacionJpaRepository,
                          JpaTutorRepository jpaTutorRepository) {
        this(studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                entrevistaJpaRepository, asignacionJpaRepository, jpaTutorRepository, null, null, null, null);
    }

    public StudentService(StudentRepositoryPort studentRepositoryPort,
                          JpaAlumnoCarreraHistorialRepository carreraHistorialRepository,
                          JpaAlumnoAuditLogRepository auditLogRepository,
                          EntrevistaJpaRepository entrevistaJpaRepository,
                          AsignacionJpaRepository asignacionJpaRepository,
                          JpaTutorRepository jpaTutorRepository,
                          PeriodoAcademicoService periodoAcademicoService,
                          AssignmentRepositoryPort assignmentRepositoryPort,
                          UsuarioRepositoryPort usuarioRepositoryPort) {
        this(studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                entrevistaJpaRepository, asignacionJpaRepository, jpaTutorRepository,
                periodoAcademicoService, assignmentRepositoryPort, usuarioRepositoryPort, null);
    }

    public StudentService(StudentRepositoryPort studentRepositoryPort,
                          JpaAlumnoCarreraHistorialRepository carreraHistorialRepository,
                          JpaAlumnoAuditLogRepository auditLogRepository,
                          EntrevistaJpaRepository entrevistaJpaRepository,
                          AsignacionJpaRepository asignacionJpaRepository,
                          JpaTutorRepository jpaTutorRepository,
                          PeriodoAcademicoService periodoAcademicoService,
                          AssignmentRepositoryPort assignmentRepositoryPort,
                          UsuarioRepositoryPort usuarioRepositoryPort,
                          TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort) {
        this.studentRepositoryPort = studentRepositoryPort;
        this.carreraHistorialRepository = carreraHistorialRepository;
        this.auditLogRepository = auditLogRepository;
        this.entrevistaJpaRepository = entrevistaJpaRepository;
        this.asignacionJpaRepository = asignacionJpaRepository;
        this.jpaTutorRepository = jpaTutorRepository;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
        this.assignmentRepositoryPort = assignmentRepositoryPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tutorPeriodoRepositoryPort = tutorPeriodoRepositoryPort;
    }

    @Override
    public List<StudentResponse> findAll() {
        List<Assignment> todasAsignaciones = cargarTodasAsignaciones();
        TutorContext tutorCtx = resolverTutorContext(todasAsignaciones);

        return studentRepositoryPort.findAll().stream()
                .filter(alumno -> alumno.getEstado() == null || alumno.getEstado() == EstadoAlumno.ACTIVO)
                .filter(alumno -> esAlumnoVisible(alumno, todasAsignaciones, tutorCtx))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<StudentResponse> findByEstado(EstadoAlumno estado) {
        if (estado == null) {
            return findAll();
        }
        List<Assignment> todasAsignaciones = cargarTodasAsignaciones();
        TutorContext tutorCtx = resolverTutorContext(todasAsignaciones);

        return studentRepositoryPort.findAll().stream()
                .filter(alumno -> {
                    EstadoAlumno e = alumno.getEstado() != null ? alumno.getEstado() : EstadoAlumno.ACTIVO;
                    return e == estado;
                })
                .filter(alumno -> esAlumnoVisible(alumno, todasAsignaciones, tutorCtx))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public Optional<StudentResponse> findByCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return Optional.empty();
        }
        return studentRepositoryPort.findByCodigo(codigo.trim())
                .map(this::toResponse);
    }

    @Override
    public Optional<StudentResponse> findById(Long id) {
        if (id == null) return Optional.empty();
        Optional<Alumno> opt = studentRepositoryPort.findById(id);
        if (opt.isEmpty()) {
            return Optional.empty();
        }

        Alumno alumno = opt.get();
        List<Assignment> todasAsignaciones = cargarTodasAsignaciones();
        TutorContext tutorCtx = resolverTutorContext(todasAsignaciones);

        if (!esAlumnoVisible(alumno, todasAsignaciones, tutorCtx)) {
            if (tutorCtx != null && tutorCtx.esTutorPuro) {
                throw new AccessDeniedException("No tienes acceso a este alumno");
            }
            return Optional.empty();
        }
        return Optional.of(toResponse(alumno));
    }

    private List<Assignment> cargarTodasAsignaciones() {
        if (assignmentRepositoryPort != null) {
            return assignmentRepositoryPort.findAll();
        }
        if (asignacionJpaRepository != null) {
            return asignacionJpaRepository.findAll().stream()
                    .map(e -> Assignment.builder()
                            .id(e.getId())
                            .tutorId(e.getTutorId())
                            .tutorNombre(e.getTutorNombre())
                            .periodo(e.getPeriodo())
                            .especialidad(e.getEspecialidad())
                            .ciclo(e.getCiclo())
                            .grupo(e.getGrupo())
                            .secciones(e.getSecciones())
                            .build())
                    .toList();
        }
        return List.of();
    }

    private boolean esAlumnoVisible(Alumno alumno, List<Assignment> todasAsignaciones, TutorContext tutorCtx) {
        if (tutorCtx != null && tutorCtx.esTutorPuro) {
            if (!tutorCtx.habilitadoPeriodoActivo) {
                return false;
            }
            return periodoAcademicoService.alumnoEsVisibleParaTutor(
                    alumno, tutorCtx.asignacionesTutor, tutorCtx.usuarioId, tutorCtx.tutorEntityId);
        }
        String periodoActivo = periodoAcademicoService.getPeriodoActivo();
        return periodoAcademicoService.alumnoPerteneceAPeriodoParaAdmin(alumno, periodoActivo, todasAsignaciones);
    }

    private TutorContext resolverTutorContext(List<Assignment> todasAsignaciones) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        boolean esAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_ADMIN_TUTOR".equals(a.getAuthority()));
        boolean esTutor = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_TUTOR".equals(a.getAuthority()));

        if (esAdmin || !esTutor) {
            return null;
        }

        String email = auth.getName();
        Long usuarioId = usuarioRepositoryPort != null && email != null
                ? usuarioRepositoryPort.findByEmail(email).map(Usuario::getId).orElse(null)
                : null;
        Long tutorEntityId = jpaTutorRepository != null && email != null
                ? jpaTutorRepository.findAll().stream()
                        .filter(t -> t.getEmail() != null && t.getEmail().equalsIgnoreCase(email))
                        .map(t -> t.getId())
                        .findFirst()
                        .orElse(null)
                : null;

        boolean habilitadoPeriodoActivo = true;
        if (tutorPeriodoRepositoryPort != null && tutorEntityId != null) {
            String periodoActivo = periodoAcademicoService.getPeriodoActivo();
            habilitadoPeriodoActivo = tutorPeriodoRepositoryPort.findByTutorId(tutorEntityId).stream()
                    .anyMatch(tp -> tp.isHabilitado() && periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoActivo));
        }

        List<Assignment> asignacionesTutor = todasAsignaciones.stream()
                .filter(asg -> asg.getTutorId() != null &&
                        ((usuarioId != null && asg.getTutorId().equals(usuarioId))
                                || (tutorEntityId != null && asg.getTutorId().equals(tutorEntityId))))
                .toList();

        return new TutorContext(true, usuarioId, tutorEntityId, habilitadoPeriodoActivo, asignacionesTutor);
    }

    private record TutorContext(boolean esTutorPuro, Long usuarioId, Long tutorEntityId, boolean habilitadoPeriodoActivo, List<Assignment> asignacionesTutor) {}

    @Override
    public StudentResponse corregir(Long id, CorregirAlumnoRequest request, Usuario solicitante) {
        Alumno alumno = studentRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el alumno con id: " + id));

        List<String> cambios = new ArrayList<>();
        if (!alumno.getNombre().equalsIgnoreCase(request.getNombre().trim())) {
            cambios.add("Nombre: '" + alumno.getNombre() + "' -> '" + request.getNombre().trim() + "'");
        }
        if (!alumno.getApellido().equalsIgnoreCase(request.getApellido().trim())) {
            cambios.add("Apellido: '" + alumno.getApellido() + "' -> '" + request.getApellido().trim() + "'");
        }
        boolean carreraCambio = !alumno.getCarrera().equalsIgnoreCase(request.getCarrera().trim());
        if (carreraCambio) {
            cambios.add("Carrera: '" + alumno.getCarrera() + "' -> '" + request.getCarrera().trim() + "'");
        }
        if (!alumno.getSemestre().equalsIgnoreCase(request.getSemestre().trim())) {
            cambios.add("Ciclo/Semestre: '" + alumno.getSemestre() + "' -> '" + request.getSemestre().trim() + "'");
        }
        if (!alumno.getGrupo().equalsIgnoreCase(request.getGrupo().trim())) {
            cambios.add("Grupo: '" + alumno.getGrupo() + "' -> '" + request.getGrupo().trim() + "'");
        }
        if (request.getEdad() != null && !request.getEdad().equals(alumno.getEdad())) {
            cambios.add("Edad: " + alumno.getEdad() + " -> " + request.getEdad());
        }

        String carreraAnterior = alumno.getCarrera();
        alumno.setNombre(request.getNombre().trim());
        alumno.setApellido(request.getApellido().trim());
        alumno.setCarrera(request.getCarrera().trim());
        alumno.setSemestre(request.getSemestre().trim());
        alumno.setGrupo(request.getGrupo().trim());
        if (request.getEdad() != null) {
            alumno.setEdad(request.getEdad());
        }

        Alumno guardado = studentRepositoryPort.save(alumno);

        // Si cambió de carrera se registra en el historial de carreras del alumno
        if (carreraCambio && carreraHistorialRepository != null) {
            carreraHistorialRepository.save(AlumnoCarreraHistorialEntity.builder()
                    .alumnoId(guardado.getId())
                    .carrera(guardado.getCarrera())
                    .carreraAnterior(carreraAnterior)
                    .ciclo(guardado.getSemestre())
                    .fechaRegistro(LocalDateTime.now())
                    .motivo("Corrección manual de alumno")
                    .build());
        }

        // Guardar auditoría (quién hizo el cambio y cuándo)
        if (auditLogRepository != null) {
            String detalle = cambios.isEmpty() ? "Sin cambios sustanciales" : String.join("; ", cambios);
            String autorEmail = (solicitante != null && solicitante.getEmail() != null) ? solicitante.getEmail() : "admin@tecsup.edu.pe";
            String autorNombre = (solicitante != null && solicitante.getNombre() != null) ? solicitante.getNombre() : "Administrador";

            auditLogRepository.save(AlumnoAuditLogEntity.builder()
                    .alumnoId(guardado.getId())
                    .modificadoPorEmail(autorEmail)
                    .modificadoPorNombre(autorNombre)
                    .fechaModificacion(LocalDateTime.now())
                    .detalleCambios(detalle)
                    .build());
        }

        return toResponse(guardado);
    }

    @Override
    public List<AlumnoCarreraHistorialDto> getHistorialCarreras(Long alumnoId) {
        if (carreraHistorialRepository == null || alumnoId == null) return List.of();
        return carreraHistorialRepository.findByAlumnoIdOrderByFechaRegistroAsc(alumnoId).stream()
                .map(h -> AlumnoCarreraHistorialDto.builder()
                        .id(h.getId())
                        .alumnoId(h.getAlumnoId())
                        .carrera(h.getCarrera())
                        .carreraAnterior(h.getCarreraAnterior())
                        .ciclo(h.getCiclo())
                        .fechaRegistro(h.getFechaRegistro())
                        .motivo(h.getMotivo())
                        .build())
                .toList();
    }

    @Override
    public List<AlumnoAuditLogDto> getAuditLogs(Long alumnoId) {
        if (auditLogRepository == null || alumnoId == null) return List.of();
        return auditLogRepository.findByAlumnoIdOrderByFechaModificacionDesc(alumnoId).stream()
                .map(a -> AlumnoAuditLogDto.builder()
                        .id(a.getId())
                        .alumnoId(a.getAlumnoId())
                        .modificadoPorEmail(a.getModificadoPorEmail())
                        .modificadoPorNombre(a.getModificadoPorNombre())
                        .fechaModificacion(a.getFechaModificacion())
                        .detalleCambios(a.getDetalleCambios())
                        .build())
                .toList();
    }

    @Override
    public StudentResponse asignarAlumnoEspecial(Long id, com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest request, Usuario solicitante) {
        Alumno alumno = studentRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el alumno con id: " + id));

        String carreraAnterior = alumno.getCarrera();
        String cReal = request.getCarreraReal().trim();
        String cTutoria = request.getCarreraTutoria().trim();
        String ciclo = request.getCiclo().trim();
        String seccion = request.getSeccion().trim().toUpperCase();

        String periodoActivo = periodoAcademicoService.getPeriodoActivo();
        Assignment asignacionDestino = buscarAsignacionActiva(cTutoria, ciclo, seccion, periodoActivo);

        alumno.setCarreraReal(cReal);
        alumno.setCarreraTutoria(cTutoria);
        alumno.setCicloTutoria(ciclo);
        alumno.setSeccionTutoria(seccion);
        alumno.setTutorId(asignacionDestino.getTutorId());
        alumno.setEstado(EstadoAlumno.ACTIVO);

        Alumno guardado = studentRepositoryPort.save(alumno);

        String tutorNombre = asignacionDestino.getTutorNombre() != null
                ? asignacionDestino.getTutorNombre()
                : "Tutor #" + asignacionDestino.getTutorId();

        // Registrar en historial de carreras del alumno
        if (carreraHistorialRepository != null) {
            carreraHistorialRepository.save(AlumnoCarreraHistorialEntity.builder()
                    .alumnoId(guardado.getId())
                    .carrera(cTutoria)
                    .carreraAnterior(carreraAnterior)
                    .ciclo(guardado.getSemestre())
                    .fechaRegistro(LocalDateTime.now())
                    .motivo("Asignado como Alumno Especial (Origen: " + cReal + ", Tutoría: " + cTutoria +
                            " - Ciclo " + ciclo + " - Sección " + seccion + ", Tutor: " + tutorNombre + ")")
                    .build());
        }

        // Registrar en AlumnoAuditLog
        if (auditLogRepository != null) {
            String autorEmail = (solicitante != null && solicitante.getEmail() != null) ? solicitante.getEmail() : "admin@tecsup.edu.pe";
            String autorNombre = (solicitante != null && solicitante.getNombre() != null) ? solicitante.getNombre() : "Administrador";
            String detalle = String.format(
                    "Asignado como Alumno Especial. Carrera real: '%s', Tutoría: '%s' (Ciclo %s, Sección %s, Tutor: %s). Reactivado a ACTIVO.",
                    cReal, cTutoria, ciclo, seccion, tutorNombre);

            auditLogRepository.save(AlumnoAuditLogEntity.builder()
                    .alumnoId(guardado.getId())
                    .modificadoPorEmail(autorEmail)
                    .modificadoPorNombre(autorNombre)
                    .fechaModificacion(LocalDateTime.now())
                    .detalleCambios(detalle)
                    .build());
        }

        return toResponse(guardado);
    }

    @Override
    public StudentResponse crearAlumnoEspecial(CrearAlumnoEspecialRequest request, Usuario solicitante) {
        String codigo = request.getCodigo().trim();
        String nombre = request.getNombre().trim();
        String apellido = request.getApellido().trim();
        String email = request.getEmail().trim().toLowerCase();
        String cReal = request.getCarreraReal().trim();
        String cTutoria = request.getCarreraTutoria().trim();
        String ciclo = request.getCiclo().trim();
        String seccion = request.getSeccion().trim().toUpperCase();

        if (!email.endsWith("@tecsup.edu.pe")) {
            throw new BadRequestException("El correo del alumno debe ser institucional (@tecsup.edu.pe).");
        }

        if (studentRepositoryPort.existsByCodigo(codigo) || studentRepositoryPort.findByCodigo(codigo).isPresent()) {
            throw new BadRequestException("Ya existe un alumno registrado con el código: " + codigo);
        }

        if (studentRepositoryPort.existsByEmail(email) || studentRepositoryPort.findByEmail(email).isPresent()) {
            throw new BadRequestException("Ya existe un alumno registrado con el correo: " + email);
        }

        String periodoActivo = periodoAcademicoService.getPeriodoActivo();
        String periodoNormalizado = periodoAcademicoService.normalizar(periodoActivo);
        Assignment asignacionDestino = buscarAsignacionActiva(cTutoria, ciclo, seccion, periodoActivo);

        Alumno alumno = Alumno.builder()
                .codigo(codigo)
                .nombre(nombre)
                .apellido(apellido)
                .email(email)
                .carrera(cReal)
                .semestre(periodoNormalizado)
                .grupo(seccion)
                .edad(request.getEdad())
                .carreraReal(cReal)
                .carreraTutoria(cTutoria)
                .cicloTutoria(ciclo)
                .seccionTutoria(seccion)
                .tutorId(asignacionDestino.getTutorId())
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno guardado = studentRepositoryPort.save(alumno);

        String tutorNombre = asignacionDestino.getTutorNombre() != null
                ? asignacionDestino.getTutorNombre()
                : "Tutor #" + asignacionDestino.getTutorId();

        if (carreraHistorialRepository != null) {
            carreraHistorialRepository.save(AlumnoCarreraHistorialEntity.builder()
                    .alumnoId(guardado.getId())
                    .carrera(cTutoria)
                    .carreraAnterior(cReal)
                    .ciclo(guardado.getSemestre())
                    .fechaRegistro(LocalDateTime.now())
                    .motivo("Registro manual de Alumno Especial (Origen: " + cReal + ", Tutoría: " + cTutoria +
                            " - Ciclo " + ciclo + " - Sección " + seccion + ", Tutor: " + tutorNombre + ")")
                    .build());
        }

        if (auditLogRepository != null) {
            String autorEmail = (solicitante != null && solicitante.getEmail() != null) ? solicitante.getEmail() : "admin@tecsup.edu.pe";
            String autorNombre = (solicitante != null && solicitante.getNombre() != null) ? solicitante.getNombre() : "Administrador";
            String detalle = String.format(
                    "Registro manual de Alumno Especial. Carrera real: '%s', Tutoría: '%s' (Ciclo %s, Sección %s, Tutor: %s, Periodo: %s).",
                    cReal, cTutoria, ciclo, seccion, tutorNombre, periodoNormalizado);

            auditLogRepository.save(AlumnoAuditLogEntity.builder()
                    .alumnoId(guardado.getId())
                    .modificadoPorEmail(autorEmail)
                    .modificadoPorNombre(autorNombre)
                    .fechaModificacion(LocalDateTime.now())
                    .detalleCambios(detalle)
                    .build());
        }

        return toResponse(guardado);
    }

    private Assignment buscarAsignacionActiva(String cTutoria, String ciclo, String seccion, String periodoActivo) {
        Assignment asignacionDestino = cargarTodasAsignaciones().stream()
                .filter(asg -> periodoAcademicoService.sonEquivalentes(asg.getPeriodo(), periodoActivo))
                .filter(asg -> asg.getEspecialidad() != null && asg.getEspecialidad().trim().equalsIgnoreCase(cTutoria))
                .filter(asg -> periodoAcademicoService.coincideCiclo(asg.getCiclo(), ciclo, periodoActivo))
                .filter(asg -> asg.getGrupo() != null && asg.getGrupo().trim().equalsIgnoreCase(seccion))
                .findFirst()
                .orElse(null);

        if (asignacionDestino == null || asignacionDestino.getTutorId() == null) {
            throw new ConflictException(String.format(
                    "No hay ningún tutor asignado a %s - Ciclo %s - Sección %s en el periodo activo (%s).",
                    cTutoria, ciclo, seccion, periodoActivo));
        }
        return asignacionDestino;
    }

    @Override
    public StudentResponse create(StudentRequest request) {
        Optional<Alumno> existenteOpt = studentRepositoryPort.findByCodigo(request.getCodigo());
        if (existenteOpt.isPresent()) {
            Alumno al = existenteOpt.get();
            boolean esEspecial = request.getTutorId() != null
                    || (request.getGrupo() != null && request.getGrupo().equalsIgnoreCase("Especial"));

            // Si estaba suspendido o se registra como Alumno Especial: se reactiva y actualiza su asignación
            if (al.getEstado() == EstadoAlumno.SUSPENDIDO || esEspecial) {
                String carreraAnt = al.getCarrera();
                boolean carreraCambio = !al.getCarrera().equalsIgnoreCase(request.getCarrera());

                al.setNombre(request.getNombre());
                al.setApellido(request.getApellido());
                al.setEmail(request.getEmail());
                al.setCarrera(request.getCarrera());
                al.setSemestre(request.getSemestre());
                al.setGrupo(request.getGrupo());
                if (request.getEdad() != null) {
                    al.setEdad(request.getEdad());
                }
                if (request.getTutorId() != null) {
                    al.setTutorId(request.getTutorId());
                }
                al.setEstado(EstadoAlumno.ACTIVO);
                Alumno guardado = studentRepositoryPort.save(al);

                if (carreraCambio && carreraHistorialRepository != null) {
                    carreraHistorialRepository.save(AlumnoCarreraHistorialEntity.builder()
                            .alumnoId(guardado.getId())
                            .carrera(guardado.getCarrera())
                            .carreraAnterior(carreraAnt)
                            .ciclo(guardado.getSemestre())
                            .fechaRegistro(LocalDateTime.now())
                            .motivo("Reactivación o asignación especial")
                            .build());
                }

                return toResponse(guardado);
            } else {
                throw new BadRequestException("Ya existe un alumno con el código: " + request.getCodigo());
            }
        }

        Alumno alumno = Alumno.builder()
                .codigo(request.getCodigo())
                .nombre(request.getNombre())
                .apellido(request.getApellido())
                .email(request.getEmail())
                .carrera(request.getCarrera())
                .semestre(request.getSemestre())
                .grupo(request.getGrupo())
                .edad(request.getEdad())
                .tutorId(request.getTutorId())
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno guardado = studentRepositoryPort.save(alumno);
        if (carreraHistorialRepository != null) {
            carreraHistorialRepository.save(AlumnoCarreraHistorialEntity.builder()
                    .alumnoId(guardado.getId())
                    .carrera(guardado.getCarrera())
                    .carreraAnterior(null)
                    .ciclo(guardado.getSemestre())
                    .fechaRegistro(LocalDateTime.now())
                    .motivo("Registro inicial de alumno")
                    .build());
        }

        return toResponse(guardado);
    }

    @Override
    public List<StudentResponse> uploadCsv(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("El archivo CSV está vacío");
        }

        String contentType = file.getContentType();
        if (contentType != null
                && !contentType.equals("text/csv")
                && !contentType.equals("application/vnd.ms-excel")
                && !contentType.equals("application/octet-stream")) {
            throw new BadRequestException("El archivo debe ser de tipo CSV");
        }

        List<Alumno> alumnos = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        Set<String> codigosEnArchivo = new HashSet<>();
        Set<String> emailsEnArchivo = new HashSet<>();
        Set<String> semestresEnCsv = new HashSet<>();

        // Formato esperado: codigo,nombre,apellido,email,carrera,semestre,grupo
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new BadRequestException("El archivo CSV está vacío");
            }

            String line;
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] fields = line.split(",", -1);

                if (fields.length < 7) {
                    errores.add("Línea " + lineNumber + ": se esperaban 7 columnas "
                            + "(codigo,nombre,apellido,email,carrera,semestre,grupo), "
                            + "se encontraron " + fields.length);
                    continue;
                }

                String codigo   = fields[0].trim();
                String nombre   = fields[1].trim();
                String apellido = fields[2].trim();
                String email    = fields[3].trim();
                String carrera  = fields[4].trim();
                String semestre = fields[5].trim();
                String grupo    = fields[6].trim();

                if (codigo.isEmpty() || nombre.isEmpty() || apellido.isEmpty()
                        || email.isEmpty() || carrera.isEmpty()
                        || semestre.isEmpty() || grupo.isEmpty()) {
                    errores.add("Línea " + lineNumber + ": todos los campos son obligatorios");
                    continue;
                }

                Optional<Alumno> alumnoExistente = studentRepositoryPort.findByCodigo(codigo);
                if (alumnoExistente.isEmpty() && !email.isEmpty()) {
                    alumnoExistente = studentRepositoryPort.findByEmail(email);
                }

                Alumno alumno;
                if (alumnoExistente.isPresent()) {
                    alumno = alumnoExistente.get();
                    alumno.setCodigo(codigo);
                    alumno.setNombre(nombre);
                    alumno.setApellido(apellido);
                    alumno.setEmail(email);
                    alumno.setCarrera(carrera);
                    alumno.setSemestre(semestre);
                    alumno.setGrupo(grupo);
                    alumno.setEstado(EstadoAlumno.ACTIVO);
                    // Si vuelve en el CSV regular, retoma la tutoría de su carrera
                    alumno.setTutorId(null);
                } else {
                    alumno = Alumno.builder()
                            .codigo(codigo)
                            .nombre(nombre)
                            .apellido(apellido)
                            .email(email)
                            .carrera(carrera)
                            .semestre(semestre)
                            .grupo(grupo)
                            .estado(EstadoAlumno.ACTIVO)
                            .build();
                }

                codigosEnArchivo.add(codigo);
                emailsEnArchivo.add(email.toLowerCase());
                semestresEnCsv.add(semestre);
                alumnos.add(alumno);
            }

        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Error al procesar el archivo CSV: " + e.getMessage());
        }

        if (!errores.isEmpty() && alumnos.isEmpty()) {
            throw new BadRequestException(
                    "No se pudo importar ningún alumno. Errores: " + String.join("; ", errores));
        }

        List<StudentResponse> guardados = studentRepositoryPort.saveAll(alumnos).stream()
                .map(this::toResponse)
                .toList();

        // Suspensión temporal de los alumnos no presentes en el CSV
        if (!alumnos.isEmpty()) {
            List<Alumno> todos = studentRepositoryPort.findAll();
            List<Alumno> aSuspender = new ArrayList<>();

            for (Alumno al : todos) {
                String cod = al.getCodigo();
                String em = al.getEmail() != null ? al.getEmail().trim().toLowerCase() : "";

                if ((cod != null && codigosEnArchivo.contains(cod)) || emailsEnArchivo.contains(em)) {
                    continue;
                }

                boolean esEspecial = esAlumnoEspecial(al);
                boolean vigente = esEspecial && tieneAsignacionVigente(al, semestresEnCsv);

                if (vigente) {
                    continue;
                }

                if (al.getEstado() != EstadoAlumno.SUSPENDIDO) {
                    al.setEstado(EstadoAlumno.SUSPENDIDO);
                    aSuspender.add(al);
                }
            }

            if (!aSuspender.isEmpty()) {
                studentRepositoryPort.saveAll(aSuspender);
            }
        }

        return guardados;
    }

    private boolean esAlumnoEspecial(Alumno alumno) {
        if (alumno == null) return false;
        boolean grupoEspecial = alumno.getGrupo() != null && alumno.getGrupo().equalsIgnoreCase("Especial");
        boolean tieneTutor = alumno.getTutorId() != null;
        boolean tieneCarreraTutoria = alumno.getCarreraTutoria() != null && !alumno.getCarreraTutoria().trim().isEmpty();
        return grupoEspecial || tieneTutor || tieneCarreraTutoria;
    }

    private boolean tieneAsignacionVigente(Alumno alumno, Set<String> semestresEnCsv) {
        if (alumno == null || semestresEnCsv == null || semestresEnCsv.isEmpty()) {
            return false;
        }
        if (alumno.getTutorId() == null && alumno.getCarreraTutoria() == null) {
            return false;
        }
        String cicloRef = (alumno.getCicloTutoria() != null && !alumno.getCicloTutoria().trim().isEmpty())
                ? alumno.getCicloTutoria().trim()
                : (alumno.getSemestre() != null ? alumno.getSemestre().trim() : null);
        if (cicloRef == null || cicloRef.isEmpty()) {
            return false;
        }
        for (String semCsv : semestresEnCsv) {
            if (coincideCiclo(cicloRef, semCsv)) {
                return true;
            }
        }
        return false;
    }

    private boolean coincideCiclo(String ciclo1, String ciclo2) {
        if (ciclo1 == null || ciclo2 == null) return false;
        String c1 = ciclo1.trim();
        String c2 = ciclo2.trim();
        if (c1.equalsIgnoreCase(c2)) return true;

        String norm1 = normalizarCiclo(c1);
        String norm2 = normalizarCiclo(c2);
        return norm1 != null && norm1.equals(norm2);
    }

    private String normalizarCiclo(String ciclo) {
        if (ciclo == null) return null;
        String c = ciclo.trim().toUpperCase().replace("CICLO", "").trim();
        return switch (c) {
            case "1", "I" -> "1";
            case "2", "II" -> "2";
            case "3", "III" -> "3";
            case "4", "IV" -> "4";
            case "5", "V" -> "5";
            case "6", "VI" -> "6";
            default -> c;
        };
    }

    private StudentResponse toResponse(Alumno alumno) {
        String nivelRiesgo = null;
        if (entrevistaJpaRepository != null && alumno.getId() != null) {
            try {
                List<EntrevistaEntity> list = entrevistaJpaRepository.findByAlumnoId(alumno.getId().toString());
                if (list != null && !list.isEmpty()) {
                    EntrevistaEntity latest = list.get(list.size() - 1);
                    nivelRiesgo = latest.getNivelRiesgo() != null ? latest.getNivelRiesgo().name() : null;
                }
            } catch (Exception ignored) {}
        }

        Long tutorId = alumno.getTutorId();
        String tutorNombre = null;
        if (tutorId != null && jpaTutorRepository != null) {
            try {
                var tutOpt = jpaTutorRepository.findById(tutorId);
                if (tutOpt.isPresent()) {
                    var t = tutOpt.get();
                    tutorNombre = ((t.getNombre() != null ? t.getNombre() : "") + " " + (t.getApellido() != null ? t.getApellido() : "")).trim();
                }
            } catch (Exception ignored) {}
        }
        boolean esEspecialSinTutor = alumno.getCarreraTutoria() != null && !alumno.getCarreraTutoria().trim().isEmpty()
                && tutorId == null;
        if (tutorNombre == null && !esEspecialSinTutor && asignacionJpaRepository != null) {
            try {
                List<AsignacionEntity> asigs = asignacionJpaRepository.findAll();
                for (AsignacionEntity as : asigs) {
                    boolean matCarrera = as.getEspecialidad() != null && as.getEspecialidad().equalsIgnoreCase(alumno.getCarrera());
                    boolean matPeriodo = periodoAcademicoService.sonEquivalentes(as.getPeriodo(), alumno.getSemestre());
                    boolean matGrupo = as.getGrupo() != null && as.getGrupo().equalsIgnoreCase(alumno.getGrupo());
                    if (matCarrera && (matPeriodo || matGrupo)) {
                        tutorNombre = as.getTutorNombre();
                        tutorId = as.getTutorId();
                        break;
                    }
                }
            } catch (Exception ignored) {}
        }

        return StudentResponse.builder()
                .id(alumno.getId())
                .codigo(alumno.getCodigo())
                .nombre(alumno.getNombre())
                .apellido(alumno.getApellido())
                .email(alumno.getEmail())
                .carrera(alumno.getCarrera())
                .semestre(alumno.getSemestre())
                .grupo(alumno.getGrupo())
                .edad(alumno.getEdad())
                .tutorId(tutorId)
                .tutorNombre(tutorNombre)
                .nivelRiesgo(nivelRiesgo)
                .carreraReal(alumno.getCarreraReal())
                .carreraTutoria(alumno.getCarreraTutoria())
                .cicloTutoria(alumno.getCicloTutoria())
                .seccionTutoria(alumno.getSeccionTutoria())
                .estado(alumno.getEstado() != null ? alumno.getEstado() : EstadoAlumno.ACTIVO)
                .build();
    }
}
