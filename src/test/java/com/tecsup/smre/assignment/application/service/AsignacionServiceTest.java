package com.tecsup.smre.assignment.application.service;

import com.tecsup.smre.assignment.application.dto.request.AssignmentRequest;
import com.tecsup.smre.assignment.application.dto.response.AssignmentResponse;
import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AsignacionServiceTest {

    private AssignmentRepositoryPort repositoryPort;
    private TutorRepositoryPort tutorRepositoryPort;
    private AsignacionService asignacionService;

    @BeforeEach
    void setUp() {
        repositoryPort = mock(AssignmentRepositoryPort.class);
        tutorRepositoryPort = mock(TutorRepositoryPort.class);
        asignacionService = new AsignacionService(repositoryPort, tutorRepositoryPort, new PeriodoAcademicoService());
    }

    @Test
    void crearNormalizaPeriodoAFormatoRomano() {
        when(tutorRepositoryPort.findById(5L)).thenReturn(Optional.of(
                Tutor.builder().id(5L).nombre("Juan").apellido("Perez").build()));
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
}
