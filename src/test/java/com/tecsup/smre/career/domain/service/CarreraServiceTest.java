package com.tecsup.smre.career.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.career.application.dto.request.ActualizarDuracionCarreraRequest;
import com.tecsup.smre.career.application.dto.request.CrearCarreraRequest;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.model.Carrera;
import com.tecsup.smre.career.domain.port.out.CarreraRepositoryPort;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoCarreraHistorialEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CarreraServiceTest {

    private CarreraRepositoryPort carreraRepositoryPort;
    private StudentRepositoryPort studentRepositoryPort;
    private AssignmentRepositoryPort assignmentRepositoryPort;
    private TutorRepositoryPort tutorRepositoryPort;
    private JpaAlumnoCarreraHistorialRepository carreraHistorialRepository;
    private CarreraService carreraService;

    @BeforeEach
    void setUp() {
        carreraRepositoryPort = mock(CarreraRepositoryPort.class);
        studentRepositoryPort = mock(StudentRepositoryPort.class);
        assignmentRepositoryPort = mock(AssignmentRepositoryPort.class);
        tutorRepositoryPort = mock(TutorRepositoryPort.class);
        carreraHistorialRepository = mock(JpaAlumnoCarreraHistorialRepository.class);

        carreraService = new CarreraService(
                carreraRepositoryPort,
                studentRepositoryPort,
                assignmentRepositoryPort,
                tutorRepositoryPort,
                carreraHistorialRepository
        );
    }

    @Test
    void crearCarreraExitoso() {
        when(carreraRepositoryPort.findAll()).thenReturn(List.of());
        when(carreraRepositoryPort.save(any(Carrera.class))).thenAnswer(invocation -> {
            Carrera c = invocation.getArgument(0);
            return Carrera.builder().id(100L).nombre(c.getNombre()).duracionCiclos(c.getDuracionCiclos()).build();
        });

        CrearCarreraRequest req = CrearCarreraRequest.builder()
                .nombre("Inteligencia Artificial")
                .duracionCiclos(6)
                .build();

        CarreraResponseDto res = carreraService.crearCarrera(req);

        assertNotNull(res);
        assertEquals(100L, res.getId());
        assertEquals("Inteligencia Artificial", res.getNombre());
        assertEquals(6, res.getDuracionCiclos());
    }

    @Test
    void crearCarreraNombreRepetidoSinImportarMayusculasNiTildes() {
        Carrera existente = Carrera.builder().id(1L).nombre("Electrónica y Automatización").duracionCiclos(6).build();
        when(carreraRepositoryPort.findAll()).thenReturn(List.of(existente));

        // Intento con mayúsculas y sin tildes
        CrearCarreraRequest req = CrearCarreraRequest.builder()
                .nombre("ELECTRONICA Y AUTOMATIZACION")
                .duracionCiclos(6)
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class, () -> carreraService.crearCarrera(req));
        assertTrue(ex.getMessage().contains("Ya existe una carrera"));
    }

    @Test
    void eliminarCarreraSinUsoExitoso() {
        Carrera carrera = Carrera.builder().id(10L).nombre("Carrera Nueva").duracionCiclos(4).build();
        when(carreraRepositoryPort.findById(10L)).thenReturn(Optional.of(carrera));
        when(studentRepositoryPort.findAll()).thenReturn(List.of());
        when(assignmentRepositoryPort.findAll()).thenReturn(List.of());
        when(tutorRepositoryPort.findAll()).thenReturn(List.of());
        when(carreraHistorialRepository.findAll()).thenReturn(List.of());

        assertDoesNotThrow(() -> carreraService.eliminarCarrera(10L));
        verify(carreraRepositoryPort, times(1)).deleteById(10L);
    }

    @Test
    void eliminarCarreraEnUsoBloqueaConDetalle() {
        Carrera carrera = Carrera.builder().id(5L).nombre("Redes y Comunicaciones").duracionCiclos(6).build();
        when(carreraRepositoryPort.findById(5L)).thenReturn(Optional.of(carrera));

        Alumno alumno = Alumno.builder().id(1L).carrera("Redes y Comunicaciones").build();
        when(studentRepositoryPort.findAll()).thenReturn(List.of(alumno));

        Assignment asg = Assignment.builder().id(2L).especialidad("REDES Y COMUNICACIONES").build();
        when(assignmentRepositoryPort.findAll()).thenReturn(List.of(asg));

        Tutor tutor = Tutor.builder().id(3L).carreras(List.of("redes y comunicaciones")).build();
        when(tutorRepositoryPort.findAll()).thenReturn(List.of(tutor));

        when(carreraHistorialRepository.findAll()).thenReturn(List.of());

        BadRequestException ex = assertThrows(BadRequestException.class, () -> carreraService.eliminarCarrera(5L));
        assertTrue(ex.getMessage().contains("No se puede eliminar la carrera"));
        assertTrue(ex.getMessage().contains("1 alumnos"));
        assertTrue(ex.getMessage().contains("1 asignaciones"));
        assertTrue(ex.getMessage().contains("1 tutores"));
        verify(carreraRepositoryPort, never()).deleteById(anyLong());
    }

    @Test
    void eliminarCarreraInexistenteLanzaNotFound() {
        when(carreraRepositoryPort.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> carreraService.eliminarCarrera(999L));
    }

    @Test
    void actualizarSeccionesBloqueaReduccionSiExistenAsignacionesEnSeccionesEliminadas() {
        Carrera carrera = Carrera.builder()
                .id(2L).nombre("Operaciones Mineras").duracionCiclos(6).cantidadSecciones(4).build();
        when(carreraRepositoryPort.findById(2L)).thenReturn(Optional.of(carrera));

        Assignment asgSeccionC = Assignment.builder()
                .id(4L).tutorId(3L).tutorNombre("Tutor Prueba")
                .periodo("2026-I").especialidad("Operaciones Mineras").ciclo("1").grupo("C").build();
        when(assignmentRepositoryPort.findAll()).thenReturn(List.of(asgSeccionC));

        ActualizarDuracionCarreraRequest req = ActualizarDuracionCarreraRequest.builder()
                .duracionCiclos(6)
                .cantidadSecciones(2) // solo A y B -> C dejaría de existir
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> carreraService.actualizarDuracion(2L, req));
        assertTrue(ex.getMessage().contains("Sección C"));
        verify(carreraRepositoryPort, never()).save(any());
    }
}
