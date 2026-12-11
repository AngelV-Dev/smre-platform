package com.tecsup.smre.dashboard.application.service;

import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.dashboard.application.dto.response.AlumnoRiesgoEstadistica;
import com.tecsup.smre.dashboard.application.dto.response.EstadisticasPorTutorResponse;
import com.tecsup.smre.dashboard.domain.port.out.EstadisticaRepositoryPort;
import com.tecsup.smre.interview.domain.model.NivelRiesgo;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstadisticasServicePeriodoTest {

    @Mock
    private EstadisticaRepositoryPort estadisticaRepositoryPort;

    @Mock
    private StudentRepositoryPort studentRepositoryPort;

    @Mock
    private EntrevistaJpaRepository entrevistaJpaRepository;

    @Mock
    private AssignmentRepositoryPort assignmentRepositoryPort;

    private PeriodoAcademicoService periodoAcademicoService;
    private EstadisticasService estadisticasService;

    @BeforeEach
    void setUp() {
        periodoAcademicoService = new PeriodoAcademicoService(); // default activo: 2026-II
        estadisticasService = new EstadisticasService(
                estadisticaRepositoryPort,
                studentRepositoryPort,
                entrevistaJpaRepository,
                periodoAcademicoService,
                assignmentRepositoryPort
        );
    }

    @Test
    @DisplayName("obtenerAlumnosRiesgo: solo cuenta alumnos del periodo activo (ignora alumnos de otros periodos)")
    void obtenerAlumnosRiesgo_soloIncluyePeriodoActivo() {
        Alumno alumno2024 = Alumno.builder()
                .id(1L)
                .nombre("Carlos")
                .apellido("Duplicado Test")
                .semestre("2024-1")
                .carrera("Diseño de Software")
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno alumno2026 = Alumno.builder()
                .id(2L)
                .nombre("Ana")
                .apellido("Gómez")
                .semestre("2026-II")
                .carrera("Diseño de Software")
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepositoryPort.findAll()).thenReturn(List.of(alumno2024, alumno2026));
        when(assignmentRepositoryPort.findAll()).thenReturn(Collections.emptyList());

        // Con periodo activo por defecto ("2026-II")
        List<AlumnoRiesgoEstadistica> riesgo2026 = estadisticasService.obtenerAlumnosRiesgo(null);
        assertThat(riesgo2026).hasSize(1);
        assertThat(riesgo2026.get(0).getSemestre()).isEqualTo("2026-II");

        // Solicitando explícitamente "2024-1" (o "2024-I")
        List<AlumnoRiesgoEstadistica> riesgo2024 = estadisticasService.obtenerAlumnosRiesgo("2024-1");
        assertThat(riesgo2024).hasSize(1);
        assertThat(riesgo2024.get(0).getSemestre()).isEqualTo("2024-1");

        // Periodo sin alumnos registrados ("2027-I")
        List<AlumnoRiesgoEstadistica> riesgo2027 = estadisticasService.obtenerAlumnosRiesgo("2027-I");
        assertThat(riesgo2027).isEmpty();
    }

    @Test
    @DisplayName("obtenerEntrevistasPorTutor: solo cuenta entrevistas cuya fecha cae en el periodo solicitado")
    void obtenerEntrevistasPorTutor_filtraPorPeriodoDeFecha() {
        // Entrevista en abril 2024 -> pertenece a 2024-I
        EntrevistaEntity e2024 = EntrevistaEntity.builder()
                .id(101L)
                .tutorId("5")
                .tutorNombre("Profesor Juan")
                .alumnoId("1")
                .alumnoNombre("Carlos")
                .alumnoApellido("Test")
                .nivelRiesgo(NivelRiesgo.MEDIO)
                .fecha(LocalDateTime.of(2024, 4, 15, 10, 0))
                .build();

        // Entrevista en octubre 2026 -> pertenece a 2026-II
        EntrevistaEntity e2026 = EntrevistaEntity.builder()
                .id(102L)
                .tutorId("5")
                .tutorNombre("Profesor Juan")
                .alumnoId("2")
                .alumnoNombre("Ana")
                .alumnoApellido("Gómez")
                .nivelRiesgo(NivelRiesgo.BAJO)
                .fecha(LocalDateTime.of(2026, 10, 5, 11, 30))
                .build();

        when(entrevistaJpaRepository.findAll()).thenReturn(List.of(e2024, e2026));

        // Periodo activo por defecto ("2026-II") -> solo cuenta e2026
        List<EstadisticasPorTutorResponse> res2026 = estadisticasService.obtenerEntrevistasPorTutor(null);
        assertThat(res2026).hasSize(1);
        assertThat(res2026.get(0).getCantidadEntrevistas()).isEqualTo(1L);

        // Periodo "2024-I" -> solo cuenta e2024
        List<EstadisticasPorTutorResponse> res2024 = estadisticasService.obtenerEntrevistasPorTutor("2024-I");
        assertThat(res2024).hasSize(1);
        assertThat(res2024.get(0).getCantidadEntrevistas()).isEqualTo(1L);

        // Periodo "2027-I" -> sin entrevistas
        List<EstadisticasPorTutorResponse> res2027 = estadisticasService.obtenerEntrevistasPorTutor("2027-I");
        assertThat(res2027).isEmpty();
    }

    @Test
    @DisplayName("Equivalencia: 2026-1 y 2026-I deben dar los mismos resultados")
    void equivalenciaPeriodos() {
        Alumno alumno = Alumno.builder()
                .id(3L)
                .nombre("Pedro")
                .apellido("Pérez")
                .semestre("2026-1")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepositoryPort.findAll()).thenReturn(List.of(alumno));
        when(assignmentRepositoryPort.findAll()).thenReturn(Collections.emptyList());

        List<AlumnoRiesgoEstadistica> res1 = estadisticasService.obtenerAlumnosRiesgo("2026-1");
        List<AlumnoRiesgoEstadistica> resI = estadisticasService.obtenerAlumnosRiesgo("2026-I");

        assertThat(res1).hasSize(1);
        assertThat(resI).hasSize(1);
        assertThat(res1.get(0).getSemestre()).isEqualTo(resI.get(0).getSemestre());
    }
}
