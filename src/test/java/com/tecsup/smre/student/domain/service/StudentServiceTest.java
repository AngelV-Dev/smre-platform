package com.tecsup.smre.student.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.exception.ConflictException;
import com.tecsup.smre.student.application.dto.request.CorregirAlumnoRequest;
import com.tecsup.smre.student.application.dto.request.CrearAlumnoEspecialRequest;
import com.tecsup.smre.student.application.dto.response.StudentResponse;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoAuditLogEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoCarreraHistorialEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoAuditLogRepository;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StudentServiceTest {

    private StudentRepositoryPort studentRepositoryPort;
    private JpaAlumnoCarreraHistorialRepository carreraHistorialRepository;
    private JpaAlumnoAuditLogRepository auditLogRepository;
    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentRepositoryPort = mock(StudentRepositoryPort.class);
        carreraHistorialRepository = mock(JpaAlumnoCarreraHistorialRepository.class);
        auditLogRepository = mock(JpaAlumnoAuditLogRepository.class);
        studentService = new StudentService(studentRepositoryPort, carreraHistorialRepository, auditLogRepository);
    }

    @Test
    void corregirAlumnoRegistraAuditoriaYCambioDeCarrera() {
        Alumno alumno = Alumno.builder()
                .id(1L)
                .codigo("2024001")
                .nombre("Carlos")
                .apellido("Mendoza")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("Ciclo 2")
                .grupo("A")
                .edad(20)
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepositoryPort.findById(1L)).thenReturn(Optional.of(alumno));
        when(studentRepositoryPort.save(any(Alumno.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario admin = Usuario.builder()
                .id(99L)
                .nombre("Admin Principal")
                .email("admin@tecsup.edu.pe")
                .rol(Role.ADMIN)
                .build();

        CorregirAlumnoRequest req = CorregirAlumnoRequest.builder()
                .nombre("Carlos Alberto")
                .apellido("Mendoza")
                .carrera("Redes y Comunicaciones") // cambio de carrera
                .semestre("Ciclo 3") // cambio de ciclo
                .grupo("B") // cambio de grupo
                .edad(21)
                .build();

        StudentResponse res = studentService.corregir(1L, req, admin);

        assertEquals("Carlos Alberto", res.getNombre());
        assertEquals("Redes y Comunicaciones", res.getCarrera());
        assertEquals("Ciclo 3", res.getSemestre());
        assertEquals("B", res.getGrupo());

        // Verificar que se guardó en el historial de carreras (Punto 12)
        ArgumentCaptor<AlumnoCarreraHistorialEntity> carreraCaptor = ArgumentCaptor.forClass(AlumnoCarreraHistorialEntity.class);
        verify(carreraHistorialRepository).save(carreraCaptor.capture());
        AlumnoCarreraHistorialEntity carreraHist = carreraCaptor.getValue();
        assertEquals(1L, carreraHist.getAlumnoId());
        assertEquals("Diseño y Desarrollo de Software", carreraHist.getCarreraAnterior());
        assertEquals("Redes y Comunicaciones", carreraHist.getCarrera());
        assertEquals("Ciclo 3", carreraHist.getCiclo());

        // Verificar que se guardó en la auditoría (Punto 8)
        ArgumentCaptor<AlumnoAuditLogEntity> auditCaptor = ArgumentCaptor.forClass(AlumnoAuditLogEntity.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AlumnoAuditLogEntity audit = auditCaptor.getValue();
        assertEquals(1L, audit.getAlumnoId());
        assertEquals("admin@tecsup.edu.pe", audit.getModificadoPorEmail());
        assertEquals("Admin Principal", audit.getModificadoPorNombre());
        assertTrue(audit.getDetalleCambios().contains("Carlos Alberto"));
        assertTrue(audit.getDetalleCambios().contains("Redes y Comunicaciones"));
    }

    @Test
    void asignarAlumnoEspecialRegistraAuditoriaHistorialYReactiva() {
        Alumno suspendido = Alumno.builder()
                .id(2L)
                .codigo("2024099")
                .nombre("Pedro")
                .apellido("Gomez")
                .email("pedro@tecsup.edu.pe")
                .carrera("Mecanica")
                .semestre("Ciclo 4")
                .grupo("A")
                .edad(21)
                .estado(EstadoAlumno.SUSPENDIDO)
                .build();

        when(studentRepositoryPort.findById(2L)).thenReturn(Optional.of(suspendido));
        when(studentRepositoryPort.save(any(Alumno.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario admin = Usuario.builder()
                .id(99L)
                .nombre("Admin Principal")
                .email("admin@tecsup.edu.pe")
                .rol(Role.ADMIN)
                .build();

        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        when(assignmentRepo.findAll()).thenReturn(List.of(
                Assignment.builder()
                        .id(10L).tutorId(5L).tutorNombre("Juan Perez")
                        .periodo("2026-II").especialidad("Diseño y Desarrollo de Software")
                        .ciclo("4").grupo("A").secciones("A").build()
        ));

        StudentService serviceConAsg = new StudentService(
                studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                null, null, null, new PeriodoAcademicoService(), assignmentRepo, null);

        com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest req =
                new com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest(
                        "Mecanica", "Diseño y Desarrollo de Software", "4", "A");

        StudentResponse res = serviceConAsg.asignarAlumnoEspecial(2L, req, admin);

        // Validar reactivación a ACTIVO, tutor_id y campos de tutoría SIN sobrescribir semestre, grupo ni carrera originales
        assertEquals(EstadoAlumno.ACTIVO, res.getEstado());
        assertEquals("Mecanica", res.getCarreraReal());
        assertEquals("Diseño y Desarrollo de Software", res.getCarreraTutoria());
        assertEquals("4", res.getCicloTutoria());
        assertEquals("A", res.getSeccionTutoria());
        assertEquals("Mecanica", res.getCarrera());
        assertEquals("Ciclo 4", res.getSemestre());
        assertEquals("A", res.getGrupo());
        assertEquals(5L, res.getTutorId());

        // Validar historial de carreras
        ArgumentCaptor<AlumnoCarreraHistorialEntity> carreraCaptor = ArgumentCaptor.forClass(AlumnoCarreraHistorialEntity.class);
        verify(carreraHistorialRepository).save(carreraCaptor.capture());
        AlumnoCarreraHistorialEntity hist = carreraCaptor.getValue();
        assertEquals(2L, hist.getAlumnoId());
        assertEquals("Mecanica", hist.getCarreraAnterior());
        assertEquals("Diseño y Desarrollo de Software", hist.getCarrera());
        assertTrue(hist.getMotivo().contains("Alumno Especial"));

        // Validar auditoría
        ArgumentCaptor<AlumnoAuditLogEntity> auditCaptor = ArgumentCaptor.forClass(AlumnoAuditLogEntity.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AlumnoAuditLogEntity audit = auditCaptor.getValue();
        assertEquals(2L, audit.getAlumnoId());
        assertEquals("admin@tecsup.edu.pe", audit.getModificadoPorEmail());
        assertTrue(audit.getDetalleCambios().contains("Alumno Especial"));
        assertTrue(audit.getDetalleCambios().contains("Mecanica"));
        assertTrue(audit.getDetalleCambios().contains("Diseño y Desarrollo de Software"));
    }

    @Test
    void asignarAlumnoEspecialAClaseSinTutorLanzaConflict409() {
        Alumno suspendido = Alumno.builder()
                .id(3L).codigo("2024100").nombre("Luis").apellido("Paredes")
                .carrera("Mecanica").semestre("4").grupo("A").estado(EstadoAlumno.SUSPENDIDO).build();

        when(studentRepositoryPort.findById(3L)).thenReturn(Optional.of(suspendido));

        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        when(assignmentRepo.findAll()).thenReturn(List.of()); // sin tutor asignado

        StudentService serviceSinTutor = new StudentService(
                studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                null, null, null, new PeriodoAcademicoService(), assignmentRepo, null);

        com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest req =
                new com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest(
                        "Mecanica", "Diseño y Desarrollo de Software", "4", "B");

        assertThrows(ConflictException.class, () -> serviceSinTutor.asignarAlumnoEspecial(3L, req, null));
        verify(studentRepositoryPort, never()).save(any());
    }

    @Test
    void asignarAlumnoEspecialNoSobrescribeSemestreGrupoNiCarreraOriginal() {
        Alumno alumno2024 = Alumno.builder()
                .id(4L).codigo("2024002").nombre("Luis").apellido("Gonzales")
                .carrera("Topografía y Geomática").semestre("2024-1").grupo("B")
                .estado(EstadoAlumno.SUSPENDIDO).build();

        when(studentRepositoryPort.findById(4L)).thenReturn(Optional.of(alumno2024));
        when(studentRepositoryPort.save(any(Alumno.class))).thenAnswer(inv -> inv.getArgument(0));

        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        when(assignmentRepo.findAll()).thenReturn(List.of(
                Assignment.builder()
                        .id(11L).tutorId(6L).tutorNombre("Karina Salas")
                        .periodo("2026-II").especialidad("Diseño y Desarrollo de Software")
                        .ciclo("2").grupo("C").secciones("C").build()
        ));

        StudentService serviceConAsg = new StudentService(
                studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                null, null, null, new PeriodoAcademicoService(), assignmentRepo, null);

        com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest req =
                new com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest(
                        "Topografía y Geomática", "Diseño y Desarrollo de Software", "2", "C");

        StudentResponse res = serviceConAsg.asignarAlumnoEspecial(4L, req, null);

        assertEquals("2024-1", res.getSemestre(), "semestre (periodo) original no debe cambiar");
        assertEquals("B", res.getGrupo(), "grupo original no debe cambiar");
        assertEquals("Topografía y Geomática", res.getCarrera(), "carrera original no debe cambiar");
        assertEquals("Topografía y Geomática", res.getCarreraReal());
        assertEquals("Diseño y Desarrollo de Software", res.getCarreraTutoria());
        assertEquals("2", res.getCicloTutoria());
        assertEquals("C", res.getSeccionTutoria());
        assertEquals(6L, res.getTutorId());
    }

    @Test
    void findAllYFindByIdFiltranPorPeriodoActivoYPorTutor() {
        PeriodoAcademicoService periodoService = new PeriodoAcademicoService(); // 2026-II
        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        UsuarioRepositoryPort usuarioRepo = mock(UsuarioRepositoryPort.class);

        StudentService serviceConFiltro = new StudentService(
                studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                null, null, null, periodoService, assignmentRepo, usuarioRepo
        );

        Alumno carlos2024 = Alumno.builder()
                .id(5L).codigo("2024001").nombre("Carlos").apellido("Duplicado Test")
                .carrera("Diseño y Desarrollo de Software").semestre("2024-1").grupo("A").estado(EstadoAlumno.ACTIVO).build();
        Alumno ana2026 = Alumno.builder()
                .id(6L).codigo("2026001").nombre("Ana").apellido("Vargas")
                .carrera("Diseño y Desarrollo de Software").semestre("2026-II").grupo("A").estado(EstadoAlumno.ACTIVO).build();
        Alumno luisOtroGrupo = Alumno.builder()
                .id(7L).codigo("2026002").nombre("Luis").apellido("Soto")
                .carrera("Diseño y Desarrollo de Software").semestre("2026-II").grupo("B").estado(EstadoAlumno.ACTIVO).build();

        when(studentRepositoryPort.findAll()).thenReturn(List.of(carlos2024, ana2026, luisOtroGrupo));
        when(studentRepositoryPort.findById(5L)).thenReturn(Optional.of(carlos2024));
        when(studentRepositoryPort.findById(6L)).thenReturn(Optional.of(ana2026));
        when(studentRepositoryPort.findById(7L)).thenReturn(Optional.of(luisOtroGrupo));

        Assignment asgTutor = Assignment.builder()
                .id(1L).tutorId(10L).periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software").ciclo("IV").grupo("A").build();
        when(assignmentRepo.findAll()).thenReturn(List.of(asgTutor));
        when(usuarioRepo.findByEmail("tutor@tecsup.edu.pe")).thenReturn(Optional.of(
                Usuario.builder().id(10L).email("tutor@tecsup.edu.pe").rol(Role.TUTOR).build()));

        try {
            // 1. Como ADMIN: ve ambos de 2026-II, pero NO a Carlos de 2024-1
            var ctxAdmin = SecurityContextHolder.createEmptyContext();
            ctxAdmin.setAuthentication(
                    new UsernamePasswordAuthenticationToken("admin@tecsup.edu.pe", null,
                            List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
            SecurityContextHolder.setContext(ctxAdmin);

            List<StudentResponse> listaAdmin = serviceConFiltro.findAll();
            assertEquals(2, listaAdmin.size());
            assertTrue(listaAdmin.stream().noneMatch(a -> a.getId().equals(5L)));
            assertTrue(serviceConFiltro.findById(5L).isEmpty());

            // 2. Como TUTOR: ve solo a Ana (Grupo A) y NO a Luis (Grupo B) ni a Carlos (2024-1)
            var ctxTutor = SecurityContextHolder.createEmptyContext();
            ctxTutor.setAuthentication(
                    new UsernamePasswordAuthenticationToken("tutor@tecsup.edu.pe", null,
                            List.of(new SimpleGrantedAuthority("ROLE_TUTOR"))));
            SecurityContextHolder.setContext(ctxTutor);

            List<StudentResponse> listaTutor = serviceConFiltro.findAll();
            assertEquals(1, listaTutor.size());
            assertEquals(6L, listaTutor.get(0).getId());
            assertTrue(serviceConFiltro.findById(6L).isPresent());
            assertThrows(AccessDeniedException.class, () -> serviceConFiltro.findById(7L));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void crearAlumnoEspecialRegistraCorrectamenteConPeriodoActivoYTutorDeClase() {
        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        when(assignmentRepo.findAll()).thenReturn(List.of(
                Assignment.builder()
                        .id(20L).tutorId(8L).tutorNombre("Rosa Torres")
                        .periodo("2026-2").especialidad("Diseño y Desarrollo de Software")
                        .ciclo("3").grupo("B").secciones("B").build()
        ));
        when(studentRepositoryPort.existsByCodigo("2026901")).thenReturn(false);
        when(studentRepositoryPort.findByCodigo("2026901")).thenReturn(Optional.empty());
        when(studentRepositoryPort.existsByEmail("nuevo.especial@tecsup.edu.pe")).thenReturn(false);
        when(studentRepositoryPort.findByEmail("nuevo.especial@tecsup.edu.pe")).thenReturn(Optional.empty());
        when(studentRepositoryPort.save(any(Alumno.class))).thenAnswer(inv -> {
            Alumno a = inv.getArgument(0);
            a.setId(50L);
            return a;
        });

        StudentService serviceConAsg = new StudentService(
                studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                null, null, null, new PeriodoAcademicoService(), assignmentRepo, null);

        CrearAlumnoEspecialRequest req = CrearAlumnoEspecialRequest.builder()
                .codigo("2026901")
                .nombre("Mateo")
                .apellido("Silva")
                .email("Nuevo.Especial@TECSUP.EDU.PE")
                .carreraReal("Mecatrónica Industrial")
                .carreraTutoria("Diseño y Desarrollo de Software")
                .ciclo("3")
                .seccion("b")
                .build();

        Usuario admin = Usuario.builder().id(1L).nombre("Admin").email("admin@tecsup.edu.pe").rol(Role.ADMIN).build();
        StudentResponse res = serviceConAsg.crearAlumnoEspecial(req, admin);

        assertEquals(50L, res.getId());
        assertEquals("2026901", res.getCodigo());
        assertEquals("nuevo.especial@tecsup.edu.pe", res.getEmail());
        assertEquals("2026-II", res.getSemestre());
        assertEquals("Mecatrónica Industrial", res.getCarrera());
        assertEquals("Mecatrónica Industrial", res.getCarreraReal());
        assertEquals("Diseño y Desarrollo de Software", res.getCarreraTutoria());
        assertEquals("3", res.getCicloTutoria());
        assertEquals("B", res.getSeccionTutoria());
        assertEquals("B", res.getGrupo());
        assertEquals(8L, res.getTutorId());
        assertEquals(EstadoAlumno.ACTIVO, res.getEstado());
    }

    @Test
    void crearAlumnoEspecialEnClaseSinTutorLanzaConflict409() {
        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        when(assignmentRepo.findAll()).thenReturn(List.of());
        when(studentRepositoryPort.existsByCodigo("2026902")).thenReturn(false);
        when(studentRepositoryPort.findByCodigo("2026902")).thenReturn(Optional.empty());
        when(studentRepositoryPort.existsByEmail("sintutor@tecsup.edu.pe")).thenReturn(false);
        when(studentRepositoryPort.findByEmail("sintutor@tecsup.edu.pe")).thenReturn(Optional.empty());

        StudentService serviceSinTutor = new StudentService(
                studentRepositoryPort, carreraHistorialRepository, auditLogRepository,
                null, null, null, new PeriodoAcademicoService(), assignmentRepo, null);

        CrearAlumnoEspecialRequest req = CrearAlumnoEspecialRequest.builder()
                .codigo("2026902")
                .nombre("Lucia")
                .apellido("Mora")
                .email("sintutor@tecsup.edu.pe")
                .carreraReal("Mecatrónica Industrial")
                .carreraTutoria("Diseño y Desarrollo de Software")
                .ciclo("4")
                .seccion("C")
                .build();

        assertThrows(ConflictException.class, () -> serviceSinTutor.crearAlumnoEspecial(req, null));
        verify(studentRepositoryPort, never()).save(any());
    }

    @Test
    void crearAlumnoEspecialConCodigoRepetidoLanzaBadRequest() {
        when(studentRepositoryPort.existsByCodigo("2024001")).thenReturn(true);

        CrearAlumnoEspecialRequest req = CrearAlumnoEspecialRequest.builder()
                .codigo("2024001")
                .nombre("Juan")
                .apellido("Diaz")
                .email("juan.diaz@tecsup.edu.pe")
                .carreraReal("Mecatrónica Industrial")
                .carreraTutoria("Diseño y Desarrollo de Software")
                .ciclo("1")
                .seccion("A")
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class, () -> studentService.crearAlumnoEspecial(req, null));
        assertTrue(ex.getMessage().contains("código"));
        verify(studentRepositoryPort, never()).save(any());
    }

    @Test
    void crearAlumnoEspecialConCorreoNoInstitucionalLanzaBadRequest() {
        CrearAlumnoEspecialRequest req = CrearAlumnoEspecialRequest.builder()
                .codigo("2026903")
                .nombre("Elena")
                .apellido("Rojas")
                .email("elena@gmail.com")
                .carreraReal("Mecatrónica Industrial")
                .carreraTutoria("Diseño y Desarrollo de Software")
                .ciclo("1")
                .seccion("A")
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class, () -> studentService.crearAlumnoEspecial(req, null));
        assertTrue(ex.getMessage().contains("@tecsup.edu.pe"));
        verify(studentRepositoryPort, never()).save(any());
    }
}
