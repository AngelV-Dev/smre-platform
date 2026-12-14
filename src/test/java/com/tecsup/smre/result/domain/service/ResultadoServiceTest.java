package com.tecsup.smre.result.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.TutorEntity;
import org.springframework.security.access.AccessDeniedException;
import com.tecsup.smre.interview.domain.model.Entrevista;
import com.tecsup.smre.interview.domain.model.NivelRiesgo;
import com.tecsup.smre.result.application.dto.response.ResultadoResponseDto;
import com.tecsup.smre.result.domain.port.out.ResultadoRepositoryPort;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResultadoServiceTest {

    private final ResultadoRepositoryPort repositoryPort = mock(ResultadoRepositoryPort.class);
    private final StudentRepositoryPort studentRepositoryPort = mock(StudentRepositoryPort.class);
    private final CarreraService carreraService = mock(CarreraService.class);
    private final ResultadoService service = new ResultadoService(repositoryPort, studentRepositoryPort, carreraService);

    private Entrevista entrevistaDeEjemplo() {
        return Entrevista.builder()
                .id(1L)
                .alumnoId("10")
                .alumnoNombre("Juana")
                .alumnoApellido("Perez")
                .tutorId("99")
                .tutorNombre("Karina Salas")
                .puntajeTotal(45)
                .nivelRiesgo(NivelRiesgo.ALTO)
                .recomendacion("Requiere seguimiento cercano")
                .observaciones("Faltas reiteradas")
                .fecha(LocalDateTime.now())
                .respuestas("ALTO,MEDIO,BAJO,ALTO,MEDIO,BAJO")
                .build();
    }

    @Test
    void adminPuedeVerCualquierResultado() {
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario admin = Usuario.builder().id(1L).rol(Role.ADMIN).build();

        ResultadoResponseDto resultado = service.getResultado(1L, admin);

        assertEquals("ALTO", resultado.getNivelRiesgo());
        assertEquals("Juana", resultado.getAlumnoNombre());
    }

    @Test
    void tutorAsignadoPuedeVerSuResultado() {
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario tutorAsignado = Usuario.builder().id(99L).rol(Role.TUTOR).build();

        ResultadoResponseDto resultado = service.getResultado(1L, tutorAsignado);

        assertEquals("ALTO", resultado.getNivelRiesgo());
    }

    @Test
    void tutorNoAsignadoNoPuedeVerElResultado() {
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario tutorAjeno = Usuario.builder().id(5L).rol(Role.TUTOR).build();

        assertThrows(AccessDeniedException.class, () -> service.getResultado(1L, tutorAjeno));
    }

    @Test
    void entrevistaInexistenteLanzaResourceNotFound() {
        when(repositoryPort.findById(404L)).thenReturn(Optional.empty());

        Usuario admin = Usuario.builder().id(1L).rol(Role.ADMIN).build();

        assertThrows(ResourceNotFoundException.class, () -> service.getResultado(404L, admin));
    }

    @Test
    void historialDevuelveTodasLasEntrevistasDelAlumnoOrdenadas() {
        Entrevista e1 = entrevistaDeEjemplo();
        Entrevista e2 = entrevistaDeEjemplo();
        e2.setId(2L);
        e2.setNivelRiesgo(NivelRiesgo.MEDIO);

        when(repositoryPort.findHistorialByAlumnoId(10L)).thenReturn(List.of(e1, e2));

        Usuario admin = Usuario.builder().id(1L).rol(Role.ADMIN).build();

        List<ResultadoResponseDto> historial = service.getHistorial(10L, admin);

        assertEquals(2, historial.size());
        assertEquals("ALTO", historial.get(0).getNivelRiesgo());
        assertEquals("MEDIO", historial.get(1).getNivelRiesgo());
    }

    @Test
    void exportarGeneraExcelValidoConDatosYRespuestas() throws Exception {
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario admin = Usuario.builder().id(1L).rol(Role.ADMIN).build();

        byte[] excelBytes = service.exportar(1L, admin);

        assertNotNull(excelBytes);
        assertTrue(excelBytes.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excelBytes))) {
            Sheet sheet = workbook.getSheet("Entrevista");
            assertNotNull(sheet);
            assertEquals("REPORTE DE ENTREVISTA - SMRE", sheet.getRow(0).getCell(0).getStringCellValue());
        }
    }

    @Test
    void exportarTutorDuenioLanzaUnauthorizedException() {
        // En entrevistaDeEjemplo el tutorId es '2'
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario tutorDuenio = Usuario.builder().id(2L).rol(Role.TUTOR).build();

        assertThrows(AccessDeniedException.class, () -> service.exportar(1L, tutorDuenio));
    }

    @Test
    void exportarTutorNoAsignadoLanzaUnauthorizedException() {
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario tutorAjeno = Usuario.builder().id(5L).rol(Role.TUTOR).build();

        assertThrows(AccessDeniedException.class, () -> service.exportar(1L, tutorAjeno));
    }

    @Test
    void exportarAdminTutorPermiteGenerarExcel() throws Exception {
        when(repositoryPort.findById(1L)).thenReturn(Optional.of(entrevistaDeEjemplo()));

        Usuario adminTutor = Usuario.builder().id(2L).rol(Role.ADMIN_TUTOR).build();

        byte[] excelBytes = service.exportar(1L, adminTutor);

        assertNotNull(excelBytes);
        assertTrue(excelBytes.length > 0);
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excelBytes))) {
            assertNotNull(workbook.getSheet("Entrevista"));
        }
    }

    @Test
    void exportarHistorialAlumnoGeneraExcelConPorcentaje() throws Exception {
        Alumno alumno = Alumno.builder()
                .id(10L)
                .codigo("2024001")
                .nombre("Juana")
                .apellido("Perez")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("IV")
                .build();

        when(studentRepositoryPort.findById(10L)).thenReturn(Optional.of(alumno));
        when(repositoryPort.findHistorialByAlumnoId(10L)).thenReturn(List.of(
                entrevistaDeEjemplo(),
                Entrevista.builder()
                        .id(2L)
                        .alumnoId("10")
                        .tutorId("99")
                        .tutorNombre("Karina Salas")
                        .puntajeTotal(30)
                        .nivelRiesgo(NivelRiesgo.MEDIO)
                        .fecha(LocalDateTime.now().minusMonths(1))
                        .build()
        ));
        when(carreraService.obtenerDuracionPorCarrera("Diseño y Desarrollo de Software")).thenReturn(6);

        Usuario admin = Usuario.builder().id(1L).rol(Role.ADMIN).build();
        byte[] bytes = service.exportarHistorialAlumno(10L, admin);

        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet1 = workbook.getSheet("Resumen del Alumno");
            assertNotNull(sheet1, "Debe contener la Hoja 1: Resumen del Alumno");
            assertEquals("RESUMEN DEL ALUMNO - SMRE", sheet1.getRow(0).getCell(0).getStringCellValue());

            Sheet sheet2 = workbook.getSheet("Entrevistas");
            assertNotNull(sheet2, "Debe contener la Hoja 2: Entrevistas");
            assertEquals("DETALLE DE ENTREVISTAS POR CICLO DE LA CARRERA", sheet2.getRow(0).getCell(0).getStringCellValue());

            // Fila 0: Título, Fila 1: Subtítulo, Fila 2: Espacio, Fila 3: Cabecera ("Ciclo", ..., "Estado")
            // Fila 4: Ciclo 1 (realizada)
            assertEquals("Realizada", sheet2.getRow(4).getCell(5).getStringCellValue());
            // Fila 5: Ciclo 2 (realizada)
            assertEquals("Realizada", sheet2.getRow(5).getCell(5).getStringCellValue());
            // Fila 6: Ciclo 3 (no realizada)
            assertEquals("No realizada", sheet2.getRow(6).getCell(5).getStringCellValue());
        }
    }

    @Test
    void tutorConAlumnoDeSuClaseYEntrevistasDeOtroTutorVeTodasLasEntrevistas() {
        AssignmentRepositoryPort asgRepo = mock(AssignmentRepositoryPort.class);
        JpaTutorRepository tutorRepo = mock(JpaTutorRepository.class);
        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);
        PeriodoAcademicoService periodoService = new PeriodoAcademicoService(); // 2026-II

        when(tutorRepo.findAll()).thenReturn(List.of(
                TutorEntity.builder().id(5L).email("tutor@tecsup.edu.pe").build()
        ));
        when(tpRepo.findByTutorId(5L)).thenReturn(List.of(
                TutorPeriodo.builder().id(1L).tutorId(5L).periodo("2026-II").habilitado(true).build()
        ));
        when(asgRepo.findAll()).thenReturn(List.of(
                Assignment.builder().id(1L).tutorId(5L).periodo("2026-II")
                        .especialidad("Diseño y Desarrollo de Software").ciclo("4").grupo("A").build()
        ));
        when(studentRepositoryPort.findById(10L)).thenReturn(Optional.of(
                Alumno.builder().id(10L).codigo("2026001").nombre("Ana").apellido("Vargas")
                        .carrera("Diseño y Desarrollo de Software").semestre("2026-II").grupo("A").build()
        ));

        Entrevista deOtroTutor = Entrevista.builder().id(1L).alumnoId("10").tutorId("99").tutorNombre("Otro Tutor").puntajeTotal(20).nivelRiesgo(NivelRiesgo.MEDIO).build();
        Entrevista propia = Entrevista.builder().id(2L).alumnoId("10").tutorId("5").tutorNombre("Juan Perez").puntajeTotal(10).nivelRiesgo(NivelRiesgo.BAJO).build();
        when(repositoryPort.findHistorialByAlumnoId(10L)).thenReturn(List.of(deOtroTutor, propia));

        ResultadoService svc = new ResultadoService(
                repositoryPort, studentRepositoryPort, carreraService, null,
                periodoService, asgRepo, tutorRepo, tpRepo);

        Usuario tutor = Usuario.builder().id(20L).email("tutor@tecsup.edu.pe").rol(Role.TUTOR).build();
        List<ResultadoResponseDto> historial = svc.getHistorial(10L, tutor);

        assertEquals(2, historial.size());
    }

    @Test
    void tutorConAlumnoDeOtraClaseYSinEntrevistasPropiasRecibe403() {
        AssignmentRepositoryPort asgRepo = mock(AssignmentRepositoryPort.class);
        JpaTutorRepository tutorRepo = mock(JpaTutorRepository.class);
        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);

        when(tutorRepo.findAll()).thenReturn(List.of(
                TutorEntity.builder().id(5L).email("tutor@tecsup.edu.pe").build()
        ));
        when(tpRepo.findByTutorId(5L)).thenReturn(List.of(
                TutorPeriodo.builder().id(1L).tutorId(5L).periodo("2026-II").habilitado(true).build()
        ));
        when(asgRepo.findAll()).thenReturn(List.of(
                Assignment.builder().id(1L).tutorId(5L).periodo("2026-II")
                        .especialidad("Diseño y Desarrollo de Software").ciclo("4").grupo("A").build()
        ));
        when(studentRepositoryPort.findById(11L)).thenReturn(Optional.of(
                Alumno.builder().id(11L).codigo("2024001").nombre("Carlos").apellido("Duplicado Test")
                        .carrera("Diseño y Desarrollo de Software").semestre("2024-1").grupo("A").build()
        ));

        Entrevista deOtroTutor = Entrevista.builder().id(3L).alumnoId("11").tutorId("99").tutorNombre("Otro Tutor").puntajeTotal(20).nivelRiesgo(NivelRiesgo.MEDIO).build();
        when(repositoryPort.findHistorialByAlumnoId(11L)).thenReturn(List.of(deOtroTutor));

        ResultadoService svc = new ResultadoService(
                repositoryPort, studentRepositoryPort, carreraService, null,
                new PeriodoAcademicoService(), asgRepo, tutorRepo, tpRepo);

        Usuario tutor = Usuario.builder().id(20L).email("tutor@tecsup.edu.pe").rol(Role.TUTOR).build();
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> svc.getHistorial(11L, tutor));
        assertEquals("No tienes acceso al historial de este alumno", ex.getMessage());
    }

    @Test
    void tutorConAlumnoEspecialAsignadoVeTodasLasEntrevistas() {
        AssignmentRepositoryPort asgRepo = mock(AssignmentRepositoryPort.class);
        JpaTutorRepository tutorRepo = mock(JpaTutorRepository.class);
        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);

        when(tutorRepo.findAll()).thenReturn(List.of(
                TutorEntity.builder().id(5L).email("tutor@tecsup.edu.pe").build()
        ));
        when(tpRepo.findByTutorId(5L)).thenReturn(List.of(
                TutorPeriodo.builder().id(1L).tutorId(5L).periodo("2026-II").habilitado(true).build()
        ));
        when(asgRepo.findAll()).thenReturn(List.of());
        when(studentRepositoryPort.findById(12L)).thenReturn(Optional.of(
                Alumno.builder().id(12L).codigo("2026099").nombre("Mateo").apellido("Silva")
                        .carrera("Mecatrónica").semestre("2026-II").grupo("A").tutorId(5L).build()
        ));

        Entrevista anterior = Entrevista.builder().id(4L).alumnoId("12").tutorId("99").tutorNombre("Otro Tutor").puntajeTotal(30).nivelRiesgo(NivelRiesgo.ALTO).build();
        when(repositoryPort.findHistorialByAlumnoId(12L)).thenReturn(List.of(anterior));

        ResultadoService svc = new ResultadoService(
                repositoryPort, studentRepositoryPort, carreraService, null,
                new PeriodoAcademicoService(), asgRepo, tutorRepo, tpRepo);

        Usuario tutor = Usuario.builder().id(20L).email("tutor@tecsup.edu.pe").rol(Role.TUTOR).build();
        List<ResultadoResponseDto> historial = svc.getHistorial(12L, tutor);

        assertEquals(1, historial.size());
    }

    @Test
    void tutorNoHabilitadoConEntrevistasPropiasVeSoloLasSuyas() {
        AssignmentRepositoryPort asgRepo = mock(AssignmentRepositoryPort.class);
        JpaTutorRepository tutorRepo = mock(JpaTutorRepository.class);
        TutorPeriodoRepositoryPort tpRepo = mock(TutorPeriodoRepositoryPort.class);

        when(tutorRepo.findAll()).thenReturn(List.of(
                TutorEntity.builder().id(5L).email("tutor@tecsup.edu.pe").build()
        ));
        // No habilitado en 2026-II
        when(tpRepo.findByTutorId(5L)).thenReturn(List.of(
                TutorPeriodo.builder().id(1L).tutorId(5L).periodo("2026-II").habilitado(false).build()
        ));
        when(asgRepo.findAll()).thenReturn(List.of(
                Assignment.builder().id(1L).tutorId(5L).periodo("2026-II")
                        .especialidad("Diseño y Desarrollo de Software").ciclo("4").grupo("A").build()
        ));
        when(studentRepositoryPort.findById(13L)).thenReturn(Optional.of(
                Alumno.builder().id(13L).codigo("2026002").nombre("Luis").apellido("Soto")
                        .carrera("Diseño y Desarrollo de Software").semestre("2026-II").grupo("A").build()
        ));

        Entrevista deOtro = Entrevista.builder().id(5L).alumnoId("13").tutorId("99").tutorNombre("Otro Tutor").puntajeTotal(20).nivelRiesgo(NivelRiesgo.MEDIO).build();
        Entrevista propia = Entrevista.builder().id(6L).alumnoId("13").tutorId("5").tutorNombre("Juan Perez").puntajeTotal(10).nivelRiesgo(NivelRiesgo.BAJO).build();
        when(repositoryPort.findHistorialByAlumnoId(13L)).thenReturn(List.of(deOtro, propia));

        ResultadoService svc = new ResultadoService(
                repositoryPort, studentRepositoryPort, carreraService, null,
                new PeriodoAcademicoService(), asgRepo, tutorRepo, tpRepo);

        Usuario tutor = Usuario.builder().id(20L).email("tutor@tecsup.edu.pe").rol(Role.TUTOR).build();
        List<ResultadoResponseDto> historial = svc.getHistorial(13L, tutor);

        assertEquals(1, historial.size());
        assertEquals(6L, historial.get(0).getEntrevistaId());
    }

    @Test
    void tutorIntentandoExportarHistorialRecibe403YAdminTutorVeHistorial() {
        when(studentRepositoryPort.findById(10L)).thenReturn(Optional.of(
                Alumno.builder().id(10L).codigo("2024001").nombre("Juana").apellido("Perez").carrera("Software").build()
        ));
        when(repositoryPort.findHistorialByAlumnoId(10L)).thenReturn(List.of(entrevistaDeEjemplo()));

        Usuario tutor = Usuario.builder().id(99L).rol(Role.TUTOR).build();
        assertThrows(AccessDeniedException.class, () -> service.exportarHistorialAlumno(10L, tutor));

        Usuario adminTutor = Usuario.builder().id(2L).rol(Role.ADMIN_TUTOR).build();
        assertEquals(1, service.getHistorial(10L, adminTutor).size());
    }

    @Test
    void exportarIndividualEHistorialConFormatoFormalYSinRespuestas() throws Exception {
        LocalDateTime fechaFija = LocalDateTime.of(2026, 4, 15, 14, 30);
        Entrevista sinRespuestas = Entrevista.builder()
                .id(77L)
                .alumnoId("10")
                .alumnoNombre("Juana")
                .alumnoApellido("Perez")
                .tutorId("99")
                .tutorNombre("Karina Salas")
                .puntajeTotal(35)
                .nivelRiesgo(NivelRiesgo.ALTO)
                .recomendacion("Seguimiento semanal")
                .observaciones("Sin observaciones adicionales")
                .fecha(fechaFija)
                .respuestas(null)
                .build();

        Alumno alumno = Alumno.builder()
                .id(10L).codigo("2026001").nombre("Juana").apellido("Perez")
                .carrera("Diseño y Desarrollo de Software").semestre("2026-I").grupo("A").build();

        when(repositoryPort.findById(77L)).thenReturn(Optional.of(sinRespuestas));
        when(studentRepositoryPort.findById(10L)).thenReturn(Optional.of(alumno));
        when(repositoryPort.findHistorialByAlumnoId(10L)).thenReturn(List.of(sinRespuestas));
        when(carreraService.obtenerDuracionPorCarrera("Diseño y Desarrollo de Software")).thenReturn(6);

        Usuario admin = Usuario.builder().id(1L).rol(Role.ADMIN).build();

        // 1. Excel individual de entrevista sin respuestas
        byte[] bytesIndividual = service.exportar(77L, admin);
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytesIndividual))) {
            Sheet sheet = wb.getSheet("Entrevista");
            assertNotNull(sheet);
            assertEquals("Documento confidencial - uso interno", sheet.getFooter().getLeft());
            assertFalse(sheet.getPrintSetup().getLandscape());

            boolean encontroFecha = false;
            boolean encontroSinRespuestas = false;
            boolean encontroCabeceraCriterio = false;
            for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                var row = sheet.getRow(r);
                if (row == null) continue;
                for (int c = 0; c < row.getLastCellNum(); c++) {
                    var cell = row.getCell(c);
                    if (cell == null) continue;
                    String txt = cell.toString();
                    if ("15/04/2026 14:30".equals(txt)) encontroFecha = true;
                    if (txt.contains("Sin respuestas individuales registradas")) encontroSinRespuestas = true;
                    if ("Criterio".equals(txt)) encontroCabeceraCriterio = true;
                }
            }
            assertTrue(encontroFecha, "La fecha debe tener formato dd/MM/yyyy HH:mm");
            assertTrue(encontroSinRespuestas, "Debe mostrar el mensaje de sin respuestas individuales");
            assertFalse(encontroCabeceraCriterio, "No debe mostrar tabla Criterio/Nivel Evaluado vacía");
        }

        // 2. Excel historial del alumno
        byte[] bytesHistorial = service.exportarHistorialAlumno(10L, admin);
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytesHistorial))) {
            Sheet s1 = wb.getSheet("Resumen del Alumno");
            Sheet s2 = wb.getSheet("Entrevistas");
            assertNotNull(s1);
            assertNotNull(s2);
            assertEquals("Documento confidencial - uso interno", s1.getFooter().getLeft());
            assertEquals("Documento confidencial - uso interno", s2.getFooter().getLeft());
            assertFalse(s1.getPrintSetup().getLandscape());
            assertFalse(s2.getPrintSetup().getLandscape());
            assertEquals("15/04/2026 14:30", s2.getRow(4).getCell(4).getStringCellValue());
            assertEquals(4, s2.getPaneInformation().getHorizontalSplitTopRow());
        }
    }
}
