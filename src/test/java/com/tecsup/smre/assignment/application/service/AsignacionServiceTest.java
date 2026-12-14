package com.tecsup.smre.assignment.application.service;

import com.tecsup.smre.assignment.application.dto.request.AssignmentRequest;
import com.tecsup.smre.assignment.application.dto.request.SincronizarAsignacionesRequest;
import com.tecsup.smre.assignment.application.dto.response.AssignmentResponse;
import com.tecsup.smre.assignment.application.dto.response.SincronizarAsignacionesResponse;
import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AsignacionServiceTest {

    private AssignmentRepositoryPort repositoryPort;
    private TutorRepositoryPort tutorRepositoryPort;
    private UsuarioRepositoryPort usuarioRepositoryPort;
    private StudentRepositoryPort studentRepositoryPort;
    private EntrevistaJpaRepository entrevistaJpaRepository;
    private AsignacionService asignacionService;

    @BeforeEach
    void setUp() {
        repositoryPort = mock(AssignmentRepositoryPort.class);
        tutorRepositoryPort = mock(TutorRepositoryPort.class);
        usuarioRepositoryPort = mock(UsuarioRepositoryPort.class);
        studentRepositoryPort = mock(StudentRepositoryPort.class);
        entrevistaJpaRepository = mock(EntrevistaJpaRepository.class);
        asignacionService = new AsignacionService(
                repositoryPort,
                tutorRepositoryPort,
                new PeriodoAcademicoService(), // activo: 2026-II
                usuarioRepositoryPort,
                studentRepositoryPort,
                entrevistaJpaRepository
        );
    }

    @Test
    void crearNormalizaPeriodoAFormatoRomano() {
        when(tutorRepositoryPort.findById(5L)).thenReturn(Optional.of(
                Tutor.builder().id(5L).nombre("Juan").apellido("Perez").build()));
        when(repositoryPort.findAll()).thenReturn(List.of());
        when(repositoryPort.save(any(Assignment.class))).thenAnswer(inv -> {
            Assignment a = inv.getArgument(0);
            a.setId(99L);
            return a;
        });

        AssignmentRequest req = new AssignmentRequest();
        req.setTutorId(5L);
        req.setPeriodo("2026-2");
        req.setEspecialidad("Diseño y Desarrollo de Software");
        req.setCiclo("IV");
        req.setGrupo("A");
        req.setSecciones("A");

        AssignmentResponse res = asignacionService.crear(req);

        assertEquals("2026-II", res.getPeriodo());
        assertEquals("A", res.getGrupo());
        assertEquals("A", res.getSecciones());
    }

    @Test
    void crearRechazaSiOtroTutorYaTieneLaMismaCarreraCicloYSeccionEnElPeriodo() {
        when(tutorRepositoryPort.findById(6L)).thenReturn(Optional.of(
                Tutor.builder().id(6L).nombre("Karina").apellido("Salas").build()));
        when(repositoryPort.findAll()).thenReturn(List.of(
                Assignment.builder()
                        .id(1L).tutorId(5L).tutorNombre("Juan Perez")
                        .periodo("2026-II").especialidad("Diseño y Desarrollo de Software")
                        .ciclo("4").grupo("A").secciones("A").build()
        ));

        AssignmentRequest req = new AssignmentRequest();
        req.setTutorId(6L);
        req.setPeriodo("2026-2");
        req.setEspecialidad("Diseño y Desarrollo de Software");
        req.setCiclo("IV");
        req.setGrupo("A");
        req.setSecciones("A");

        BadRequestException ex = assertThrows(BadRequestException.class, () -> asignacionService.crear(req));
        assertTrue(ex.getMessage().contains("Juan Perez"));
        verify(repositoryPort, never()).save(any());
    }

    @Test
    void listarPorPeriodoEncuentraRegistrosEquivalentes() {
        Assignment a2024Num = Assignment.builder().id(8L).tutorId(5L).tutorNombre("Juan Perez")
                .periodo("2024-1").especialidad("Diseño y Desarrollo de Software").ciclo("1").grupo("A").build();
        Assignment a2026 = Assignment.builder().id(10L).tutorId(5L).tutorNombre("Juan Perez")
                .periodo("2026-1").especialidad("Topografía y Geomática").ciclo("1").grupo("B").build();

        when(repositoryPort.findAll()).thenReturn(List.of(a2024Num, a2026));

        List<AssignmentResponse> res = asignacionService.listarPorPeriodo("2024-I");

        assertEquals(1, res.size());
        assertEquals(8L, res.get(0).getId());
        assertEquals("2024-1", res.get(0).getPeriodo());
    }

    @Test
    void sincronizarTutorPideConfirmacionSiDesmarcaGrupoConEntrevistasYRespetaPeriodosAnteriores() {
        when(tutorRepositoryPort.findById(5L)).thenReturn(Optional.of(
                Tutor.builder().id(5L).nombre("Juan").apellido("Perez").email("tutor@tecsup.edu.pe").build()));

        Assignment asgActiva = Assignment.builder()
                .id(20L).tutorId(5L).tutorNombre("Juan Perez")
                .periodo("2026-II").especialidad("Diseño y Desarrollo de Software").ciclo("3").grupo("A").secciones("A").build();
        Assignment asgHistorica = Assignment.builder()
                .id(8L).tutorId(5L).tutorNombre("Juan Perez")
                .periodo("2024-1").especialidad("Diseño y Desarrollo de Software").ciclo("1").grupo("A").secciones("A").build();

        when(repositoryPort.findAll()).thenReturn(List.of(asgActiva, asgHistorica));

        Alumno al = Alumno.builder()
                .id(50L).carrera("Diseño y Desarrollo de Software").semestre("3").grupo("A").build();
        when(studentRepositoryPort.findAll()).thenReturn(List.of(al));

        EntrevistaEntity ent2026II = EntrevistaEntity.builder()
                .id(100L).alumnoId("50").tutorId("5").fecha(LocalDateTime.of(2026, 9, 10, 10, 0)).build();
        when(entrevistaJpaRepository.findAll()).thenReturn(List.of(ent2026II));

        // Primer intento sin confirmar -> debe pedir confirmación y NO borrar nada
        SincronizarAsignacionesRequest reqSinConfirmar = SincronizarAsignacionesRequest.builder()
                .items(List.of())
                .confirmarConEntrevistas(false)
                .build();

        SincronizarAsignacionesResponse resp1 = asignacionService.sincronizarTutor(5L, reqSinConfirmar);
        assertTrue(resp1.isConfirmacionRequerida());
        assertNotNull(resp1.getAdvertencia());
        verify(repositoryPort, never()).deleteById(anyLong());

        // Segundo intento confirmado -> elimina solo asgActiva (20L), nunca asgHistorica (8L)
        SincronizarAsignacionesRequest reqConfirmado = SincronizarAsignacionesRequest.builder()
                .items(List.of())
                .confirmarConEntrevistas(true)
                .build();

        SincronizarAsignacionesResponse resp2 = asignacionService.sincronizarTutor(5L, reqConfirmado);
        assertFalse(resp2.isConfirmacionRequerida());
        verify(repositoryPort, times(1)).deleteById(20L);
        verify(repositoryPort, never()).deleteById(8L);
    }
}
