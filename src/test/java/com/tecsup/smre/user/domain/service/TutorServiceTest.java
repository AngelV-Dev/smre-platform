package com.tecsup.smre.user.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.auth.domain.service.RoleAssignmentService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.application.dto.request.EditarTutorRequest;
import com.tecsup.smre.user.application.dto.request.TutorRequest;
import com.tecsup.smre.user.application.dto.response.CambioPeriodoTutorResponse;
import com.tecsup.smre.user.application.dto.response.HabilitarPeriodoAnteriorResponse;
import com.tecsup.smre.user.application.dto.response.TutorResponse;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.model.TutorPeriodoLog;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TutorServiceTest {

    @Test
    void actualizarNormalizaCarrerasYPermiteQuitarTodas() {
        TutorRepositoryPort tutorRepository = mock(TutorRepositoryPort.class);
        Tutor tutor = Tutor.builder()
                .id(1L)
                .nombre("Tutor")
                .apellido("Prueba")
                .email("tutor@tecsup.edu.pe")
                .telefono("999999999")
                .rol(Role.TUTOR)
                .carreras(List.of("Anterior"))
                .build();
        when(tutorRepository.findById(1L)).thenReturn(Optional.of(tutor));
        when(tutorRepository.save(any(Tutor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TutorService service = new TutorService(
                tutorRepository,
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class));
        EditarTutorRequest request = new EditarTutorRequest(
                "Tutor", "Prueba", "999999999", null, List.of(" Software ", "software"));

        var response = service.actualizar(1L, request);

        assertEquals(List.of("Software"), response.getCarreras());
        assertTrue(response.isCarrerasConfiguradas());

        request.setCarreras(List.of());
        response = service.actualizar(1L, request);

        assertEquals(List.of(), response.getCarreras());
        assertTrue(response.isCarrerasConfiguradas());
    }

    @Test
    @DisplayName("Crear tutor sin correo debe lanzar BadRequestException")
    void crearSinEmailLanzaExcepcion() {
        TutorService service = new TutorService(
                mock(TutorRepositoryPort.class),
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class),
                mock(EmailMatriculadoRepositoryPort.class));

        TutorRequest req = new TutorRequest("Ana", "Gomez", null, null, "987654321", Role.TUTOR);
        assertThrows(BadRequestException.class, () -> service.crear(req));
    }

    @Test
    @DisplayName("Crear tutor con correo no matriculado debe lanzar BadRequestException")
    void crearConEmailNoMatriculadoLanzaExcepcion() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("no.matriculado@tecsup.edu.pe")).thenReturn(false);

        TutorService service = new TutorService(
                mock(TutorRepositoryPort.class),
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class),
                emailRepo);

        TutorRequest req = new TutorRequest("Ana", "Gomez", "no.matriculado@tecsup.edu.pe", null, "987654321", Role.TUTOR);
        BadRequestException ex = assertThrows(BadRequestException.class, () -> service.crear(req));
        assertTrue(ex.getMessage().contains("no está matriculado"));
    }

    @Test
    @DisplayName("Crear tutor con correo ya registrado en tutores debe lanzar BadRequestException")
    void crearConEmailYaRegistradoEnTutoresLanzaExcepcion() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("ya.existe@tecsup.edu.pe")).thenReturn(true);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        when(tutorRepo.existsByEmail("ya.existe@tecsup.edu.pe")).thenReturn(true);

        TutorService service = new TutorService(
                tutorRepo,
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class),
                emailRepo);

        TutorRequest req = new TutorRequest("Ana", "Gomez", "ya.existe@tecsup.edu.pe", null, "987654321", Role.TUTOR);
        assertThrows(BadRequestException.class, () -> service.crear(req));
    }

    @Test
    @DisplayName("Crear tutor con correo matriculado y no usado crea perfil correctamente")
    void crearConEmailMatriculadoValidoTieneExito() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("docente@tecsup.edu.pe")).thenReturn(true);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        when(tutorRepo.existsByEmail("docente@tecsup.edu.pe")).thenReturn(false);
        when(tutorRepo.save(any(Tutor.class))).thenAnswer(i -> {
            Tutor t = i.getArgument(0);
            t.setId(10L);
            return t;
        });

        UsuarioRepositoryPort usuarioRepo = mock(UsuarioRepositoryPort.class);
        when(usuarioRepo.findByEmail("docente@tecsup.edu.pe")).thenReturn(Optional.empty());

        PasswordEncoderPort passwordEncoder = mock(PasswordEncoderPort.class);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPass");

        TutorService service = new TutorService(
                tutorRepo,
                passwordEncoder,
                usuarioRepo,
                mock(RoleAssignmentService.class),
                emailRepo);

        TutorRequest req = new TutorRequest("Ana", "Gomez", "docente@tecsup.edu.pe", null, "987654321", Role.TUTOR);
        TutorResponse res = service.crear(req);

        assertNotNull(res);
        assertEquals("docente@tecsup.edu.pe", res.getEmail());
        assertEquals("Ana", res.getNombre());
        verify(usuarioRepo).save(any(Usuario.class));
        verify(tutorRepo).save(any(Tutor.class));
    }

    @Test
    void crearTutorHabilitaAutomaticamenteEnPeriodoActivoYRegistraLog() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("nuevo.tutor@tecsup.edu.pe")).thenReturn(true);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        when(tutorRepo.existsByEmail("nuevo.tutor@tecsup.edu.pe")).thenReturn(false);
        when(tutorRepo.save(any(Tutor.class))).thenAnswer(i -> {
            Tutor t = i.getArgument(0);
            t.setId(25L);
            return t;
        });
        UsuarioRepositoryPort usuarioRepo = mock(UsuarioRepositoryPort.class);
        when(usuarioRepo.findByEmail("nuevo.tutor@tecsup.edu.pe")).thenReturn(Optional.empty());
        PasswordEncoderPort passwordEncoder = mock(PasswordEncoderPort.class);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);
        when(tpRepo.save(any(TutorPeriodo.class))).thenAnswer(i -> i.getArgument(0));
        when(tpRepo.findByTutorId(25L)).thenReturn(List.of(
                TutorPeriodo.builder().id(1L).tutorId(25L).periodo("2026-II").habilitado(true).build()
        ));

        TutorService service = new TutorService(
                tutorRepo, passwordEncoder, usuarioRepo, mock(RoleAssignmentService.class),
                emailRepo, tpRepo, new PeriodoAcademicoService(), null, null, null);

        TutorRequest req = new TutorRequest("Carlos", "Ramos", "nuevo.tutor@tecsup.edu.pe", null, "999888777", Role.TUTOR);
        TutorResponse res = service.crear(req);

        assertTrue(res.isHabilitadoPeriodoActivo());
        ArgumentCaptor<TutorPeriodo> tpCap = ArgumentCaptor.forClass(TutorPeriodo.class);
        verify(tpRepo).save(tpCap.capture());
        assertEquals("2026-II", tpCap.getValue().getPeriodo());
        assertTrue(tpCap.getValue().isHabilitado());

        ArgumentCaptor<TutorPeriodoLog> logCap = ArgumentCaptor.forClass(TutorPeriodoLog.class);
        verify(tpRepo).saveLog(logCap.capture());
        assertEquals("HABILITADO", logCap.getValue().getAccion());
    }

    @Test
    void quitarTutorDePeriodoActivoPideConfirmacionYAlConfirmarLiberaEspecialesYSoloBorraAsignacionesActivas() {
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        Tutor tutor = Tutor.builder()
                .id(3L).nombre("Juan").apellido("Perez").email("tutor@tecsup.edu.pe")
                .rol(Role.TUTOR).activo(true).build();
        when(tutorRepo.findById(3L)).thenReturn(Optional.of(tutor));

        UsuarioRepositoryPort usuarioRepo = mock(UsuarioRepositoryPort.class);
        when(usuarioRepo.findByEmail("tutor@tecsup.edu.pe")).thenReturn(Optional.of(
                Usuario.builder().id(30L).email("tutor@tecsup.edu.pe").rol(Role.TUTOR).build()
        ));

        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);
        when(tpRepo.findByTutorId(3L)).thenReturn(List.of(
                TutorPeriodo.builder().id(10L).tutorId(3L).periodo("2026-II").habilitado(true).build()
        ));
        when(tpRepo.save(any(TutorPeriodo.class))).thenAnswer(i -> i.getArgument(0));

        AssignmentRepositoryPort asgRepo = mock(AssignmentRepositoryPort.class);
        Assignment asgActiva = Assignment.builder().id(100L).tutorId(3L).periodo("2026-II").especialidad("Software").ciclo("4").grupo("A").build();
        Assignment asgPasada = Assignment.builder().id(101L).tutorId(3L).periodo("2025-II").especialidad("Software").ciclo("2").grupo("A").build();
        when(asgRepo.findAll()).thenReturn(List.of(asgActiva, asgPasada));

        StudentRepositoryPort studentRepo = mock(StudentRepositoryPort.class);
        Alumno especialActivo = Alumno.builder()
                .id(50L).codigo("2026050").nombre("Mateo").apellido("Silva")
                .carrera("Mecatrónica").semestre("2026-II").grupo("B")
                .carreraReal("Mecatrónica").carreraTutoria("Software").cicloTutoria("4").seccionTutoria("A")
                .tutorId(3L).estado(EstadoAlumno.ACTIVO).build();
        when(studentRepo.findAll()).thenReturn(List.of(especialActivo));
        when(studentRepo.save(any(Alumno.class))).thenAnswer(i -> i.getArgument(0));

        EntrevistaJpaRepository entRepo = mock(EntrevistaJpaRepository.class);
        when(entRepo.findAll()).thenReturn(List.of(
                EntrevistaEntity.builder().id(200L).tutorId("3").alumnoId("50").fecha(LocalDateTime.of(2026, 9, 15, 10, 0)).build()
        ));

        TutorService service = new TutorService(
                tutorRepo, mock(PasswordEncoderPort.class), usuarioRepo, mock(RoleAssignmentService.class),
                null, tpRepo, new PeriodoAcademicoService(), asgRepo, studentRepo, entRepo);

        // Paso 1: sin confirmar -> pide confirmación mostrando asignaciones, entrevistas y alumnos especiales
        CambioPeriodoTutorResponse paso1 = service.cambiarHabilitacionPeriodoActivo(3L, false, false, "admin@tecsup.edu.pe");
        assertTrue(paso1.isConfirmacionRequerida());
        assertEquals(1, paso1.getAsignacionesCount());
        assertEquals(1, paso1.getEntrevistasCount());
        assertEquals(1, paso1.getAlumnosEspeciales().size());
        assertTrue(paso1.getAlumnosEspeciales().get(0).contains("Mateo Silva"));
        verify(asgRepo, never()).deleteById(any());

        // Paso 2: confirmado -> deshabilita, borra solo asignación activa, libera tutorId en especial conservando carreraTutoria, y NO toca entrevistas
        CambioPeriodoTutorResponse paso2 = service.cambiarHabilitacionPeriodoActivo(3L, false, true, "admin@tecsup.edu.pe");
        assertFalse(paso2.isConfirmacionRequerida());
        assertFalse(paso2.isHabilitado());
        verify(asgRepo).deleteById(100L);
        verify(asgRepo, never()).deleteById(101L);
        verify(entRepo, never()).deleteById(any());

        assertNull(especialActivo.getTutorId());
        assertEquals("Software", especialActivo.getCarreraTutoria());
        assertEquals("4", especialActivo.getCicloTutoria());
        assertEquals("A", especialActivo.getSeccionTutoria());
    }

    @Test
    void habilitarDesdePeriodoAnteriorYMigracionIdempotente() {
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        Tutor t1 = Tutor.builder().id(1L).nombre("Juan").apellido("Perez").email("j@tecsup.edu.pe").rol(Role.TUTOR).activo(true).build();
        when(tutorRepo.findAll()).thenReturn(List.of(t1));
        when(tutorRepo.findById(1L)).thenReturn(Optional.of(t1));

        List<TutorPeriodo> dbPeriodos = new ArrayList<>();
        dbPeriodos.add(TutorPeriodo.builder().id(1L).tutorId(1L).periodo("2026-I").habilitado(true).build());

        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);
        when(tpRepo.findAll()).thenAnswer(i -> List.copyOf(dbPeriodos));
        when(tpRepo.findByTutorId(1L)).thenAnswer(i -> dbPeriodos.stream().filter(tp -> tp.getTutorId().equals(1L)).toList());
        when(tpRepo.save(any(TutorPeriodo.class))).thenAnswer(i -> {
            TutorPeriodo tp = i.getArgument(0);
            if (tp.getId() == null) {
                tp.setId((long) dbPeriodos.size() + 1);
                dbPeriodos.add(tp);
            }
            return tp;
        });

        AssignmentRepositoryPort asgRepo = mock(AssignmentRepositoryPort.class);
        when(asgRepo.findAll()).thenReturn(List.of(
                Assignment.builder().id(10L).tutorId(1L).periodo("2026-1").build()
        ));

        TutorService service = new TutorService(
                tutorRepo, mock(PasswordEncoderPort.class), mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class), null, tpRepo, new PeriodoAcademicoService(), asgRepo, null, null);

        // Migración idempotente: como 2026-I ya existe, no duplica
        assertEquals(0, service.migrarDesdeAsignaciones());
        assertEquals(1, dbPeriodos.size());

        // Habilitar desde periodo anterior (2026-I -> 2026-II)
        HabilitarPeriodoAnteriorResponse copyRes = service.habilitarDesdePeriodoAnterior("admin@tecsup.edu.pe");
        assertEquals("2026-I", copyRes.getPeriodoAnterior());
        assertEquals("2026-II", copyRes.getPeriodoActivo());
        assertEquals(1, copyRes.getHabilitadosCount());
        assertEquals(2, dbPeriodos.size());
    }
}
