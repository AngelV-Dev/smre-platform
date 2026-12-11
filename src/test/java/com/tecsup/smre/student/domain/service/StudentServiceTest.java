package com.tecsup.smre.student.domain.service;

import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.student.application.dto.request.CorregirAlumnoRequest;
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

        com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest req =
                new com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest("Mecanica", "Diseño y Desarrollo de Software");

        StudentResponse res = studentService.asignarAlumnoEspecial(2L, req, admin);

        // Validar reactivación a ACTIVO y campos
        assertEquals(EstadoAlumno.ACTIVO, res.getEstado());
        assertEquals("Mecanica", res.getCarreraReal());
        assertEquals("Diseño y Desarrollo de Software", res.getCarreraTutoria());
        assertEquals("Diseño y Desarrollo de Software", res.getCarrera());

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
}
