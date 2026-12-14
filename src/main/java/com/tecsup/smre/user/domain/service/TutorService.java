package com.tecsup.smre.user.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.application.dto.request.EditarTutorRequest;
import com.tecsup.smre.user.application.dto.request.TutorRequest;
import com.tecsup.smre.user.application.dto.response.CambioPeriodoTutorResponse;
import com.tecsup.smre.user.application.dto.response.HabilitarPeriodoAnteriorResponse;
import com.tecsup.smre.user.application.dto.response.TutorResponse;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.model.TutorPeriodoLog;
import com.tecsup.smre.user.domain.port.in.TutorUseCase;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;

import com.tecsup.smre.auth.domain.service.RoleAssignmentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.model.EmailMatriculado;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
public class TutorService implements TutorUseCase {

    private final TutorRepositoryPort tutorRepositoryPort;
    private final PasswordEncoderPort passwordEncoderPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final RoleAssignmentService roleAssignmentService;
    private final EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort;
    private final TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final AssignmentRepositoryPort assignmentRepositoryPort;
    private final StudentRepositoryPort studentRepositoryPort;
    private final EntrevistaJpaRepository entrevistaJpaRepository;

    public TutorService(TutorRepositoryPort tutorRepositoryPort,
                        PasswordEncoderPort passwordEncoderPort,
                        UsuarioRepositoryPort usuarioRepositoryPort,
                        RoleAssignmentService roleAssignmentService) {
        this(tutorRepositoryPort, passwordEncoderPort, usuarioRepositoryPort, roleAssignmentService,
                null, null, null, null, null, null);
    }

    public TutorService(TutorRepositoryPort tutorRepositoryPort,
                        PasswordEncoderPort passwordEncoderPort,
                        UsuarioRepositoryPort usuarioRepositoryPort,
                        RoleAssignmentService roleAssignmentService,
                        EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort) {
        this(tutorRepositoryPort, passwordEncoderPort, usuarioRepositoryPort, roleAssignmentService,
                emailMatriculadoRepositoryPort, null, null, null, null, null);
    }

    public TutorService(TutorRepositoryPort tutorRepositoryPort,
                        PasswordEncoderPort passwordEncoderPort,
                        UsuarioRepositoryPort usuarioRepositoryPort,
                        RoleAssignmentService roleAssignmentService,
                        EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort,
                        TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort,
                        PeriodoAcademicoService periodoAcademicoService,
                        AssignmentRepositoryPort assignmentRepositoryPort,
                        StudentRepositoryPort studentRepositoryPort,
                        EntrevistaJpaRepository entrevistaJpaRepository) {
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.passwordEncoderPort = passwordEncoderPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.roleAssignmentService = roleAssignmentService;
        this.emailMatriculadoRepositoryPort = emailMatriculadoRepositoryPort;
        this.tutorPeriodoRepositoryPort = tutorPeriodoRepositoryPort;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
        this.assignmentRepositoryPort = assignmentRepositoryPort;
        this.studentRepositoryPort = studentRepositoryPort;
        this.entrevistaJpaRepository = entrevistaJpaRepository;
    }

    @Override
    public TutorResponse crear(TutorRequest request) {
        String email = request.getEmail();
        if (email == null || email.isBlank()) {
            throw new BadRequestException("El correo institucional es obligatorio.");
        }
        email = email.trim().toLowerCase();

        if (!email.endsWith("@tecsup.edu.pe")) {
            throw new BadRequestException("Solo se permiten correos institucionales de Tecsup (@tecsup.edu.pe)");
        }

        if (emailMatriculadoRepositoryPort != null && !emailMatriculadoRepositoryPort.existsByEmail(email)) {
            throw new BadRequestException("El correo " + email + " no está matriculado. Primero debe matricularlo en Matrícula de Correos.");
        }

        if (tutorRepositoryPort.existsByEmail(email) || usuarioRepositoryPort.findByEmail(email).isPresent()) {
            throw new BadRequestException("Ya existe un perfil registrado con el correo: " + email);
        }

        String rawPassword = (request.getPassword() != null && !request.getPassword().isBlank())
                ? request.getPassword()
                : "Tutor123*";
        String passwordEncriptado = passwordEncoderPort.encode(rawPassword);
        Role rol = request.getRol() != null ? request.getRol() : Role.TUTOR;

        usuarioRepositoryPort.save(Usuario.builder()
                .nombre(request.getNombre() + " " + request.getApellido())
                .email(email)
                .password(passwordEncriptado)
                .rol(rol)
                .activo(true)
                .build());

        Tutor tutor = Tutor.builder()
                .nombre(request.getNombre())
                .apellido(request.getApellido())
                .email(email)
                .password(passwordEncriptado)
                .telefono(request.getTelefono())
                .rol(rol)
                .activo(true)
                .build();

        Tutor saved = tutorRepositoryPort.save(tutor);

        // Tutor nuevo (TUTOR o ADMIN_TUTOR) queda habilitado automáticamente en el periodo activo
        if (rol != Role.ADMIN && tutorPeriodoRepositoryPort != null && saved.getId() != null) {
            String periodoActivo = periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo());
            tutorPeriodoRepositoryPort.save(TutorPeriodo.builder()
                    .tutorId(saved.getId())
                    .periodo(periodoActivo)
                    .habilitado(true)
                    .build());
            registrarPeriodoLog(saved, periodoActivo, "HABILITADO", obtenerAdminActual(),
                    "Habilitación automática al registrar tutor");
        }

        return toResponse(saved);
    }

    private String normalizarParaEmail(String texto) {
        if (texto == null) return "";
        String clean = texto.trim().toLowerCase();
        String nfdNormalized = Normalizer.normalize(clean, Normalizer.Form.NFD);
        return nfdNormalized.replaceAll("[^a-z0-9]", "");
    }

    @Override
    public List<TutorResponse> listar() {
        return tutorRepositoryPort.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public TutorResponse obtener(Long id) {
        Tutor tutor = tutorRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado con id: " + id));
        return toResponse(tutor);
    }

    @Override
    public TutorResponse actualizar(Long id, EditarTutorRequest request) {
        Tutor tutor = tutorRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado con id: " + id));

        tutor.setNombre(request.getNombre());
        tutor.setApellido(request.getApellido());
        tutor.setTelefono(request.getTelefono());

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            tutor.setPassword(passwordEncoderPort.encode(request.getPassword()));
        }

        if (request.getCarreras() != null) {
            tutor.setCarreras(normalizarCarreras(request.getCarreras()));
            tutor.setCarrerasConfiguradas(true);
        }

        return toResponse(tutorRepositoryPort.save(tutor));
    }

    @Override
    public void cambiarEstado(Long id, boolean activo) {
        Tutor tutor = tutorRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado con id: " + id));
        tutor.setActivo(activo);
        tutorRepositoryPort.save(tutor);

        // También actualizar en tabla usuarios para bloquear el login
        usuarioRepositoryPort.findByEmail(tutor.getEmail())
                .ifPresent(usuario -> {
                    usuario.setActivo(activo);
                    usuarioRepositoryPort.save(usuario);
                });
    }

    @Override
    @Transactional
    public String cambiarRol(Long id, Role rol, String adminEmail) {
        Tutor tutor = tutorRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado con id: " + id));

        if (adminEmail != null && adminEmail.equalsIgnoreCase(tutor.getEmail())) {
            throw new BadRequestException("No puedes cambiar tu propio rol.");
        }

        Usuario usuario = usuarioRepositoryPort.findByEmail(tutor.getEmail())
                .orElse(null);

        Role rolActualUsuarios = usuario != null ? usuario.getRol() : tutor.getRol();

        if (usuario != null && usuario.getRol() != tutor.getRol()) {
            log.warn("Discrepancia detectada para {}: usuarios.rol={} vs tutores.rol={}",
                    tutor.getEmail(), usuario.getRol(), tutor.getRol());
        }

        if (rolActualUsuarios == rol) {
            return "El usuario ya tiene asignado el rol " + rol.name() + ". No se realizaron cambios.";
        }

        tutor.setRol(rol);
        tutorRepositoryPort.save(tutor);

        if (usuario != null) {
            usuario.setRol(rol);
            usuarioRepositoryPort.save(usuario);
        }

        roleAssignmentService.registrarLog(tutor.getEmail(), rolActualUsuarios, rol, adminEmail);

        return "Rol actualizado correctamente a " + rol.name();
    }

    @Override
    public void eliminar(Long id) {
        Tutor tutor = tutorRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado con id: " + id));
        
        usuarioRepositoryPort.findByEmail(tutor.getEmail())
                .ifPresent(usuario -> {
                    usuarioRepositoryPort.delete(usuario);
                });
                
        tutorRepositoryPort.deleteById(id);
    }

    @Override
    @Transactional
    public CambioPeriodoTutorResponse cambiarHabilitacionPeriodoActivo(Long id, boolean habilitado, boolean confirmar, String adminEmail) {
        Tutor tutor = tutorRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado con id: " + id));

        if (tutor.getRol() == Role.ADMIN) {
            throw new BadRequestException("Los usuarios con rol ADMIN no requieren habilitación por periodo.");
        }

        String periodoActivo = periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo());
        String actor = (adminEmail != null && !adminEmail.isBlank()) ? adminEmail : obtenerAdminActual();

        if (habilitado) {
            guardarHabilitacionPeriodo(tutor.getId(), periodoActivo, true);
            registrarPeriodoLog(tutor, periodoActivo, "HABILITADO", actor,
                    "Habilitado manualmente en el periodo activo");
            return CambioPeriodoTutorResponse.builder()
                    .confirmacionRequerida(false)
                    .periodo(periodoActivo)
                    .habilitado(true)
                    .build();
        }

        Long usuarioId = usuarioRepositoryPort.findByEmail(tutor.getEmail()).map(Usuario::getId).orElse(null);

        List<Assignment> todasAsignaciones = assignmentRepositoryPort != null ? assignmentRepositoryPort.findAll() : List.of();
        List<Assignment> asignacionesPeriodo = todasAsignaciones.stream()
                .filter(a -> periodoAcademicoService.sonEquivalentes(a.getPeriodo(), periodoActivo))
                .filter(a -> esDelTutor(a.getTutorId(), tutor.getId(), usuarioId))
                .toList();

        List<EntrevistaEntity> entrevistasPeriodo = entrevistaJpaRepository != null
                ? entrevistaJpaRepository.findAll().stream()
                        .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodoActivo))
                        .filter(e -> esDelTutorStr(e.getTutorId(), tutor.getId(), usuarioId))
                        .toList()
                : List.of();

        List<Alumno> especialesPeriodo = studentRepositoryPort != null
                ? studentRepositoryPort.findAll().stream()
                        .filter(al -> al.getTutorId() != null && esDelTutor(al.getTutorId(), tutor.getId(), usuarioId))
                        .filter(al -> periodoAcademicoService.alumnoPerteneceAPeriodoParaAdmin(al, periodoActivo, todasAsignaciones))
                        .toList()
                : List.of();

        List<String> nombresEspeciales = especialesPeriodo.stream()
                .map(al -> ((al.getNombre() != null ? al.getNombre() : "") + " " +
                        (al.getApellido() != null ? al.getApellido() : "")).trim() +
                        (al.getCodigo() != null ? " (" + al.getCodigo() + ")" : ""))
                .toList();

        if (!confirmar && (!asignacionesPeriodo.isEmpty() || !entrevistasPeriodo.isEmpty() || !especialesPeriodo.isEmpty())) {
            List<String> partes = new ArrayList<>();
            if (!asignacionesPeriodo.isEmpty()) {
                partes.add(asignacionesPeriodo.size() + " asignación(es) de clase");
            }
            if (!entrevistasPeriodo.isEmpty()) {
                partes.add(entrevistasPeriodo.size() + " entrevista(s) registrada(s)");
            }
            if (!especialesPeriodo.isEmpty()) {
                partes.add(especialesPeriodo.size() + " alumno(s) especial(es): " + String.join(", ", nombresEspeciales));
            }
            String detalleMsg = String.join("; ", partes);
            return CambioPeriodoTutorResponse.builder()
                    .confirmacionRequerida(true)
                    .advertencia("En el periodo " + periodoActivo + ", este tutor tiene: " + detalleMsg +
                            ". Si confirmas quitarlo, se eliminarán sus asignaciones de este periodo y los alumnos especiales quedarán sin tutor para reasignarlos (sus entrevistas se conservan intactas).")
                    .periodo(periodoActivo)
                    .habilitado(true)
                    .asignacionesCount(asignacionesPeriodo.size())
                    .entrevistasCount(entrevistasPeriodo.size())
                    .alumnosEspeciales(nombresEspeciales)
                    .build();
        }

        // Confirmado o sin dependencias activas: deshabilitar en el periodo activo, eliminar solo asignaciones del periodo activo
        // y limpiar tutor_id en alumnos especiales del periodo activo (conservando entrevistas y periodos anteriores)
        guardarHabilitacionPeriodo(tutor.getId(), periodoActivo, false);

        for (Assignment asg : asignacionesPeriodo) {
            assignmentRepositoryPort.deleteById(asg.getId());
        }

        for (Alumno esp : especialesPeriodo) {
            esp.setTutorId(null);
            studentRepositoryPort.save(esp);
        }

        String detalleLog = String.format(
                "Quitado del periodo activo. Asignaciones eliminadas: %d, Alumnos especiales liberados: %d, Entrevistas conservadas: %d",
                asignacionesPeriodo.size(), especialesPeriodo.size(), entrevistasPeriodo.size());
        registrarPeriodoLog(tutor, periodoActivo, "QUITADO", actor, detalleLog);

        return CambioPeriodoTutorResponse.builder()
                .confirmacionRequerida(false)
                .periodo(periodoActivo)
                .habilitado(false)
                .asignacionesCount(asignacionesPeriodo.size())
                .entrevistasCount(entrevistasPeriodo.size())
                .alumnosEspeciales(nombresEspeciales)
                .build();
    }

    @Override
    @Transactional
    public HabilitarPeriodoAnteriorResponse habilitarDesdePeriodoAnterior(String adminEmail) {
        String periodoActivo = periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo());
        String periodoAnterior = periodoAcademicoService.getPeriodoAnterior(periodoActivo);
        String actor = (adminEmail != null && !adminEmail.isBlank()) ? adminEmail : obtenerAdminActual();

        if (tutorPeriodoRepositoryPort == null) {
            return HabilitarPeriodoAnteriorResponse.builder()
                    .periodoAnterior(periodoAnterior)
                    .periodoActivo(periodoActivo)
                    .habilitadosCount(0)
                    .yaHabilitadosCount(0)
                    .build();
        }

        List<TutorPeriodo> previos = tutorPeriodoRepositoryPort.findAll().stream()
                .filter(tp -> tp.isHabilitado() && periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoAnterior))
                .toList();

        int habilitados = 0;
        int yaHabilitados = 0;

        for (TutorPeriodo prev : previos) {
            Tutor tutor = tutorRepositoryPort.findById(prev.getTutorId()).orElse(null);
            if (tutor == null || tutor.getRol() == Role.ADMIN || !tutor.isActivo()) {
                continue;
            }
            if (estaHabilitadoEnPeriodo(tutor.getId(), periodoActivo)) {
                yaHabilitados++;
                continue;
            }
            guardarHabilitacionPeriodo(tutor.getId(), periodoActivo, true);
            registrarPeriodoLog(tutor, periodoActivo, "COPIA_PERIODO_ANTERIOR", actor,
                    "Habilitado masivamente desde el periodo " + periodoAnterior + " (sin copiar clases)");
            habilitados++;
        }

        return HabilitarPeriodoAnteriorResponse.builder()
                .periodoAnterior(periodoAnterior)
                .periodoActivo(periodoActivo)
                .habilitadosCount(habilitados)
                .yaHabilitadosCount(yaHabilitados)
                .build();
    }

    @Override
    public List<TutorPeriodoLog> listarHistorialPeriodos() {
        if (tutorPeriodoRepositoryPort == null) {
            return List.of();
        }
        return tutorPeriodoRepositoryPort.findAllLogsOrderByFechaDesc();
    }

    @Override
    public boolean estaHabilitadoEnPeriodo(Long tutorId, String periodo) {
        if (tutorId == null || tutorPeriodoRepositoryPort == null) {
            return true;
        }
        Tutor tutor = tutorRepositoryPort.findById(tutorId).orElse(null);
        if (tutor != null && tutor.getRol() == Role.ADMIN) {
            return true;
        }
        String periodoNorm = periodoAcademicoService.normalizar(periodo);
        return tutorPeriodoRepositoryPort.findByTutorId(tutorId).stream()
                .anyMatch(tp -> tp.isHabilitado() && periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoNorm));
    }

    @Transactional
    public int migrarDesdeAsignaciones() {
        if (tutorPeriodoRepositoryPort == null || assignmentRepositoryPort == null) {
            return 0;
        }
        List<Assignment> asignaciones = assignmentRepositoryPort.findAll();
        List<Tutor> tutores = tutorRepositoryPort.findAll();
        int creados = 0;

        for (Assignment asg : asignaciones) {
            if (asg.getTutorId() == null || asg.getPeriodo() == null || asg.getPeriodo().isBlank()) {
                continue;
            }
            Tutor tutor = resolverTutorDeAsignacion(asg.getTutorId(), tutores);
            if (tutor == null || tutor.getRol() == Role.ADMIN) {
                continue;
            }
            String periodoNorm = periodoAcademicoService.normalizar(asg.getPeriodo());
            boolean yaExiste = tutorPeriodoRepositoryPort.findByTutorId(tutor.getId()).stream()
                    .anyMatch(tp -> periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoNorm));
            if (!yaExiste) {
                tutorPeriodoRepositoryPort.save(TutorPeriodo.builder()
                        .tutorId(tutor.getId())
                        .periodo(periodoNorm)
                        .habilitado(true)
                        .build());
                registrarPeriodoLog(tutor, periodoNorm, "MIGRACION", "SISTEMA",
                        "Migración inicial desde asignaciones existentes");
                creados++;
            }
        }
        return creados;
    }

    @Transactional
    public void asegurarHabilitacionEnPeriodoActivo(String email) {
        if (tutorPeriodoRepositoryPort == null || email == null || email.isBlank()) {
            return;
        }
        Tutor tutor = tutorRepositoryPort.findAll().stream()
                .filter(t -> t.getEmail() != null && t.getEmail().equalsIgnoreCase(email.trim()))
                .findFirst()
                .orElse(null);
        if (tutor == null || tutor.getId() == null || tutor.getRol() == Role.ADMIN) {
            return;
        }
        String periodoActivo = periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo());
        boolean yaExiste = tutorPeriodoRepositoryPort.findByTutorId(tutor.getId()).stream()
                .anyMatch(tp -> periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoActivo));
        if (!yaExiste) {
            tutorPeriodoRepositoryPort.save(TutorPeriodo.builder()
                    .tutorId(tutor.getId())
                    .periodo(periodoActivo)
                    .habilitado(true)
                    .build());
            registrarPeriodoLog(tutor, periodoActivo, "HABILITADO", "SISTEMA",
                    "Habilitación inicial en periodo activo " + periodoActivo);
        }
    }

    private Tutor resolverTutorDeAsignacion(Long rawTutorId, List<Tutor> tutores) {
        for (Tutor t : tutores) {
            if (t.getId() != null && t.getId().equals(rawTutorId)) {
                return t;
            }
        }
        if (usuarioRepositoryPort != null) {
            // Fallback si la asignación antigua guardó usuarios.id en lugar de tutores.id
            for (Tutor t : tutores) {
                Long uId = usuarioRepositoryPort.findByEmail(t.getEmail()).map(Usuario::getId).orElse(null);
                if (uId != null && uId.equals(rawTutorId)) {
                    return t;
                }
            }
        }
        return null;
    }

    private void guardarHabilitacionPeriodo(Long tutorId, String periodoNorm, boolean habilitado) {
        if (tutorPeriodoRepositoryPort == null) return;
        TutorPeriodo existente = tutorPeriodoRepositoryPort.findByTutorId(tutorId).stream()
                .filter(tp -> periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoNorm))
                .findFirst()
                .orElse(null);
        if (existente != null) {
            existente.setPeriodo(periodoNorm);
            existente.setHabilitado(habilitado);
            tutorPeriodoRepositoryPort.save(existente);
        } else {
            tutorPeriodoRepositoryPort.save(TutorPeriodo.builder()
                    .tutorId(tutorId)
                    .periodo(periodoNorm)
                    .habilitado(habilitado)
                    .build());
        }
    }

    private void registrarPeriodoLog(Tutor tutor, String periodo, String accion, String realizadoPor, String detalle) {
        if (tutorPeriodoRepositoryPort == null || tutor == null) return;
        String nombreCompleto = ((tutor.getNombre() != null ? tutor.getNombre() : "") + " " +
                (tutor.getApellido() != null ? tutor.getApellido() : "")).trim();
        tutorPeriodoRepositoryPort.saveLog(TutorPeriodoLog.builder()
                .tutorId(tutor.getId())
                .tutorEmail(tutor.getEmail())
                .tutorNombre(nombreCompleto)
                .periodo(periodo)
                .accion(accion)
                .realizadoPor(realizadoPor != null ? realizadoPor : "SISTEMA")
                .fecha(LocalDateTime.now())
                .detalle(detalle)
                .build());
    }

    private String obtenerAdminActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
            return auth.getName();
        }
        return "SISTEMA";
    }

    private boolean esDelTutor(Long idEnRegistro, Long tutorEntityId, Long usuarioId) {
        if (idEnRegistro == null) return false;
        return (tutorEntityId != null && idEnRegistro.equals(tutorEntityId))
                || (usuarioId != null && idEnRegistro.equals(usuarioId));
    }

    private boolean esDelTutorStr(String idStr, Long tutorEntityId, Long usuarioId) {
        if (idStr == null || idStr.isBlank()) return false;
        try {
            return esDelTutor(Long.parseLong(idStr.trim()), tutorEntityId, usuarioId);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private TutorResponse toResponse(Tutor tutor) {
        String periodoActivo = periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo());
        boolean habilitadoEnPeriodo = (tutor.getRol() == Role.ADMIN) || estaHabilitadoEnPeriodo(tutor.getId(), periodoActivo);
        return TutorResponse.builder()
                .id(tutor.getId())
                .nombre(tutor.getNombre())
                .apellido(tutor.getApellido())
                .email(tutor.getEmail())
                .telefono(tutor.getTelefono())
                .rol(tutor.getRol().name())
                .activo(tutor.isActivo())
                .carreras(tutor.getCarreras() == null ? List.of() : List.copyOf(tutor.getCarreras()))
                .carrerasConfiguradas(tutor.isCarrerasConfiguradas())
                .habilitadoPeriodoActivo(habilitadoEnPeriodo)
                .periodoActivoEvaluado(periodoActivo)
                .build();
    }

    private List<String> normalizarCarreras(List<String> carreras) {
        Map<String, String> carrerasUnicas = new LinkedHashMap<>();
        for (String carrera : carreras) {
            if (carrera == null || carrera.isBlank()) {
                continue;
            }
            String nombre = carrera.trim();
            carrerasUnicas.putIfAbsent(nombre.toLowerCase(Locale.ROOT), nombre);
        }
        return new ArrayList<>(carrerasUnicas.values());
    }
}