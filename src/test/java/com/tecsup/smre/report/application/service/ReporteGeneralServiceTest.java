package com.tecsup.smre.report.application.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.infrastructure.adapter.out.persistence.JpaUsuarioRepository;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.interview.domain.model.NivelRiesgo;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData;
import com.tecsup.smre.report.domain.model.ReporteDescargaLog;
import com.tecsup.smre.report.domain.port.out.ReporteDescargaLogRepositoryPort;
import com.tecsup.smre.report.infrastructure.adapter.out.excel.ReporteGeneralExcelExporter;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReporteGeneralServiceTest {

    @Test
    void totalesDeResumenCoincidenConPorTutorYPorCarreraYGeneraExcelValido() throws Exception {
        StudentRepositoryPort studentRepo = mock(StudentRepositoryPort.class);
        EntrevistaJpaRepository entrevistaRepo = mock(EntrevistaJpaRepository.class);
        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        JpaUsuarioRepository usuarioRepo = mock(JpaUsuarioRepository.class);
        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);
        CarreraService carreraService = mock(CarreraService.class);
        ReporteDescargaLogRepositoryPort logRepo = mock(ReporteDescargaLogRepositoryPort.class);
        when(logRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        Tutor tHabilitado = Tutor.builder().id(1L).nombre("Juan").apellido("Perez").email("juan@tecsup.edu.pe").rol(Role.TUTOR).activo(true).build();
        Tutor tNoHabilitado = Tutor.builder().id(2L).nombre("Rosa").apellido("Torres").email("rosa@tecsup.edu.pe").rol(Role.TUTOR).activo(true).build();
        Tutor adminPuro = Tutor.builder().id(3L).nombre("Admin").apellido("Principal").email("admin@tecsup.edu.pe").rol(Role.ADMIN).activo(true).build();
        when(tutorRepo.findAll()).thenReturn(List.of(tHabilitado, tNoHabilitado, adminPuro));
        when(usuarioRepo.findAll()).thenReturn(List.of());
        when(tpRepo.findAll()).thenReturn(List.of(
                TutorPeriodo.builder().id(1L).tutorId(1L).periodo("2026-I").habilitado(true).build()
        ));
        when(carreraService.listarCarreras()).thenReturn(List.of(
                CarreraResponseDto.builder().id(1L).nombre("Diseño y Desarrollo de Software").duracionCiclos(6).cantidadSecciones(4).build(),
                CarreraResponseDto.builder().id(2L).nombre("Mecatrónica Industrial").duracionCiclos(6).cantidadSecciones(4).build()
        ));

        when(assignmentRepo.findAll()).thenReturn(List.of(
                Assignment.builder().id(10L).tutorId(1L).tutorNombre("Juan Perez").periodo("2026-1")
                        .especialidad("Diseño y Desarrollo de Software").ciclo("4").grupo("A").build()
        ));

        Alumno al1 = Alumno.builder().id(101L).codigo("A001").nombre("Ana").apellido("Vargas")
                .carrera("Diseño y Desarrollo de Software").semestre("2026-I").grupo("A").estado(EstadoAlumno.ACTIVO).build();
        Alumno al2 = Alumno.builder().id(102L).codigo("A002").nombre("Luis").apellido("Soto")
                .carrera("Diseño y Desarrollo de Software").semestre("2026-I").grupo("A").estado(EstadoAlumno.ACTIVO).build();
        Alumno alEspecialSinTutor = Alumno.builder().id(103L).codigo("A003").nombre("Mateo").apellido("Silva")
                .carrera("Mecatrónica Industrial").semestre("2026-I").grupo("B")
                .carreraReal("Mecatrónica Industrial").carreraTutoria("Diseño y Desarrollo de Software")
                .cicloTutoria("4").seccionTutoria("A").tutorId(null).estado(EstadoAlumno.ACTIVO).build();
        when(studentRepo.findAll()).thenReturn(List.of(al1, al2, alEspecialSinTutor));

        // Entrevista realizada en 2026-I por tutor 2 (hoy no habilitado en 2026-I)
        when(entrevistaRepo.findAll()).thenReturn(List.of(
                EntrevistaEntity.builder().id(500L).alumnoId("101").alumnoNombre("Ana").alumnoApellido("Vargas")
                        .tutorId("2").tutorNombre("Rosa Torres").puntajeTotal(15).nivelRiesgo(NivelRiesgo.ALTO)
                        .recomendacion("Derivación").observaciones("Confidencial").fecha(LocalDateTime.of(2026, 4, 15, 10, 0)).build()
        ));

        ReporteGeneralService service = new ReporteGeneralService(
                studentRepo, entrevistaRepo, assignmentRepo, tutorRepo, usuarioRepo,
                tpRepo, carreraService, new PeriodoAcademicoService(), logRepo, new ReporteGeneralExcelExporter());

        Usuario admin = Usuario.builder().id(99L).nombre("Admin").email("admin@tecsup.edu.pe").rol(Role.ADMIN).build();
        ReporteGeneralData preview = service.obtenerVistaPrevia("2026-I", admin);

        // Verificar coincidencia exacta de totales entre Resumen general, Por tutor y Por carrera
        int sumTutorAlumnos = preview.getPorTutor().stream().mapToInt(ReporteGeneralData.ResumenTutorRow::getAlumnosAsignados).sum();
        int sumTutorEntrevistados = preview.getPorTutor().stream().mapToInt(ReporteGeneralData.ResumenTutorRow::getEntrevistados).sum();
        int sumTutorAlto = preview.getPorTutor().stream().mapToInt(ReporteGeneralData.ResumenTutorRow::getRiesgoAlto).sum();
        int sumTutorSinEval = preview.getPorTutor().stream().mapToInt(ReporteGeneralData.ResumenTutorRow::getSinEvaluar).sum();

        int sumCarreraAlumnos = preview.getPorCarrera().stream().mapToInt(ReporteGeneralData.ResumenCarreraRow::getAlumnos).sum();
        int sumCarreraEntrevistados = preview.getPorCarrera().stream().mapToInt(ReporteGeneralData.ResumenCarreraRow::getEntrevistados).sum();
        int sumCarreraAlto = preview.getPorCarrera().stream().mapToInt(ReporteGeneralData.ResumenCarreraRow::getRiesgoAlto).sum();
        int sumCarreraSinEval = preview.getPorCarrera().stream().mapToInt(ReporteGeneralData.ResumenCarreraRow::getSinEvaluar).sum();

        assertEquals(3, preview.getTotalAlumnos());
        assertEquals(preview.getTotalAlumnos(), sumTutorAlumnos);
        assertEquals(preview.getTotalAlumnos(), sumCarreraAlumnos);
        assertEquals(preview.getAlumnosEntrevistados(), sumTutorEntrevistados);
        assertEquals(preview.getAlumnosEntrevistados(), sumCarreraEntrevistados);
        assertEquals(preview.getRiesgoAlto(), sumTutorAlto);
        assertEquals(preview.getRiesgoAlto(), sumCarreraAlto);
        assertEquals(preview.getSinEvaluar(), sumTutorSinEval);
        assertEquals(preview.getSinEvaluar(), sumCarreraSinEval);

        // Advertencias amarillas por alumno sin tutor y tutor no habilitado con entrevistas
        assertEquals(1, preview.getAlumnosSinTutor());
        assertEquals(1, preview.getTutoresNoHabilitadosConEntrevistas());
        assertFalse(preview.getAdvertencias().isEmpty());

        // ADMIN puro sin entrevistas NO debe aparecer en Por tutor
        assertTrue(preview.getPorTutor().stream().noneMatch(t -> t.getTutorNombre().contains("Admin")));
        // Tutor no habilitado con entrevista SÍ aparece como "No habilitado"
        assertTrue(preview.getPorTutor().stream().anyMatch(t -> t.getTutorNombre().equals("Rosa Torres") && "No habilitado".equals(t.getEstadoPeriodo())));

        // 1. Exportar SIN detalle (7 hojas) y re-abrir con POI
        byte[] bytesSinDetalle = service.generarExcel("2026-I", false, admin);
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytesSinDetalle))) {
            assertEquals(7, wb.getNumberOfSheets());
            assertEquals("Resumen general", wb.getSheetName(0));
            assertEquals("Por tutor", wb.getSheetName(1));
            assertEquals("Por carrera", wb.getSheetName(2));
            assertEquals("Por clase", wb.getSheetName(3));
            assertEquals("Sin entrevistar", wb.getSheetName(4));
            assertEquals("Alumnos especiales", wb.getSheetName(5));
            assertEquals("Notas y criterios", wb.getSheetName(6));
            assertEquals("Documento confidencial - uso interno", wb.getSheetAt(0).getFooter().getLeft());
        }

        // 2. Exportar CON detalle (8 hojas) y verificar log de auditoría
        byte[] bytesConDetalle = service.generarExcel("2026-I", true, admin);
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytesConDetalle))) {
            assertEquals(8, wb.getNumberOfSheets());
            assertEquals("Detalle de Entrevistas", wb.getSheetName(6));
            assertEquals("Notas y criterios", wb.getSheetName(7));
        }

        ArgumentCaptor<ReporteDescargaLog> logCap = ArgumentCaptor.forClass(ReporteDescargaLog.class);
        verify(logRepo, times(2)).save(logCap.capture());
        assertTrue(logCap.getAllValues().get(1).isIncluirDetalle());
        assertEquals("2026-I", logCap.getAllValues().get(1).getPeriodo());
    }

    @Test
    void periodoSinDatosLanzaBadRequestYNoGeneraExcel() {
        StudentRepositoryPort studentRepo = mock(StudentRepositoryPort.class);
        EntrevistaJpaRepository entrevistaRepo = mock(EntrevistaJpaRepository.class);
        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        JpaUsuarioRepository usuarioRepo = mock(JpaUsuarioRepository.class);

        when(studentRepo.findAll()).thenReturn(List.of());
        when(entrevistaRepo.findAll()).thenReturn(List.of());
        when(assignmentRepo.findAll()).thenReturn(List.of());
        when(tutorRepo.findAll()).thenReturn(List.of());
        when(usuarioRepo.findAll()).thenReturn(List.of());

        ReporteGeneralService service = new ReporteGeneralService(
                studentRepo, entrevistaRepo, assignmentRepo, tutorRepo, usuarioRepo,
                null, null, new PeriodoAcademicoService(), null, new ReporteGeneralExcelExporter());

        ReporteGeneralData preview = service.obtenerVistaPrevia("2029-I", null);
        assertTrue(preview.isSinDatos());
        assertThrows(BadRequestException.class, () -> service.generarExcel("2029-I", false, null));
    }

    @Test
    void alumnoConPeriodoInvalidoNoFallaYGeneraAdvertencia() throws Exception {
        StudentRepositoryPort studentRepo = mock(StudentRepositoryPort.class);
        EntrevistaJpaRepository entrevistaRepo = mock(EntrevistaJpaRepository.class);
        AssignmentRepositoryPort assignmentRepo = mock(AssignmentRepositoryPort.class);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        JpaUsuarioRepository usuarioRepo = mock(JpaUsuarioRepository.class);

        Alumno valido = Alumno.builder().id(1L).codigo("2026001").nombre("Ana").apellido("Vargas")
                .carrera("Diseño y Desarrollo de Software").semestre("2026-I").grupo("A").estado(EstadoAlumno.ACTIVO).build();
        Alumno inesCiclo = Alumno.builder().id(2L).codigo("A836455").nombre("Ines").apellido("Delgado")
                .carrera("Administración de Redes y Comunicaciones").semestre("3").grupo("A")
                .tutorId(5L).estado(EstadoAlumno.ACTIVO).build();

        when(studentRepo.findAll()).thenReturn(List.of(valido, inesCiclo));
        when(entrevistaRepo.findAll()).thenReturn(List.of());
        when(assignmentRepo.findAll()).thenReturn(List.of());
        when(tutorRepo.findAll()).thenReturn(List.of());
        when(usuarioRepo.findAll()).thenReturn(List.of());

        ReporteGeneralService service = new ReporteGeneralService(
                studentRepo, entrevistaRepo, assignmentRepo, tutorRepo, usuarioRepo,
                null, null, new PeriodoAcademicoService(), null, new ReporteGeneralExcelExporter());

        List<String> periodos = service.listarPeriodosDisponibles();
        assertFalse(periodos.contains("3"));

        ReporteGeneralData preview = service.obtenerVistaPrevia("2026-I", null);
        assertFalse(preview.isSinDatos());
        assertEquals(1, preview.getTotalAlumnos());
        assertEquals(1, preview.getAlumnosPeriodoInvalido());
        assertTrue(preview.getAdvertencias().stream().anyMatch(a -> a.contains("1 alumno(s) tienen un periodo inválido")));

        byte[] bytes = service.generarExcel("2026-I", false, null);
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            assertEquals(7, wb.getNumberOfSheets());
        }
    }
}
