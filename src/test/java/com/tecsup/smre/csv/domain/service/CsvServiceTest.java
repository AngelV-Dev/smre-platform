package com.tecsup.smre.csv.domain.service;

import com.tecsup.smre.csv.application.dto.response.CsvUploadResponseDto;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class CsvServiceTest {

    private final StudentRepositoryPort studentRepositoryPort = mock(StudentRepositoryPort.class);
    private final CsvService csvService = new CsvService(studentRepositoryPort);

    // ------------------------------------------------------------------ //
    //  Caso: ÉXITO COMPLETO — todos los alumnos se guardan correctamente  //
    // ------------------------------------------------------------------ //

    @Test
    void cargaExitosaRetornaExitosoTrue() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,Juana,Perez,jperez@tecsup.edu.pe,Software,2024-1,A\n"
                + "2024002,Pedro,Lopez,plopez@tecsup.edu.pe,Software,2024-1,B\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.existsByCodigo(anyString())).thenReturn(false);
        when(studentRepositoryPort.existsByEmail(anyString())).thenReturn(false);
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(2, reporte.getTotalProcesados());
        assertEquals(2, reporte.getGuardados());
        assertEquals(0, reporte.getErrores());
        assertTrue(reporte.isExitoso(), "La carga deberia ser marcada como exitosa");
        assertTrue(reporte.getDetalleErrores().isEmpty());
        verify(studentRepositoryPort).saveAll(any());
    }

    @Test
    void cargaCorrectamenteAlumnosValidos() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,Juana,Perez,jperez@tecsup.edu.pe,Software,2024-1,A\n"
                + "2024002,Pedro,Lopez,plopez@tecsup.edu.pe,Software,2024-1,B\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.existsByCodigo(any())).thenReturn(false);
        when(studentRepositoryPort.existsByEmail(any())).thenReturn(false);
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(2, reporte.getTotalProcesados());
        assertEquals(2, reporte.getGuardados());
        assertEquals(0, reporte.getErrores());
        verify(studentRepositoryPort).saveAll(any());
    }

    // ------------------------------------------------------------------ //
    //  Caso: ACTUALIZACIÓN — Alumno existente se actualiza (upsert)      //
    // ------------------------------------------------------------------ //

    @Test
    void actualizaAlumnoExistenteConservandoDatos() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,Juana,Perez,jperez@tecsup.edu.pe,Software,Ciclo 3,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        Alumno alumnoExistente = Alumno.builder()
                .id(10L)
                .codigo("2024001")
                .nombre("Juana")
                .apellido("Perez")
                .email("jperez@tecsup.edu.pe")
                .carrera("Software")
                .semestre("Ciclo 2")
                .grupo("A")
                .build();

        when(studentRepositoryPort.findByCodigo("2024001")).thenReturn(java.util.Optional.of(alumnoExistente));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(1, reporte.getTotalProcesados());
        assertEquals(1, reporte.getGuardados());
        assertEquals(0, reporte.getErrores());
        assertTrue(reporte.isExitoso());
        assertEquals("Ciclo 3", alumnoExistente.getSemestre());
        assertEquals(10L, alumnoExistente.getId());
    }

    // ------------------------------------------------------------------ //
    //  Caso: FALLO — email duplicado en BD                                //
    // ------------------------------------------------------------------ //

    @Test
    void detectaEmailDuplicadoEnBD() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024099,Ana,Torres,atorres@tecsup.edu.pe,Sistemas,2024-1,C\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.existsByCodigo("2024099")).thenReturn(false);
        when(studentRepositoryPort.existsByEmail("atorres@tecsup.edu.pe")).thenReturn(true);

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(1, reporte.getTotalProcesados());
        assertEquals(0, reporte.getGuardados());
        assertEquals(1, reporte.getErrores());
        assertFalse(reporte.isExitoso());
        assertTrue(reporte.getDetalleErrores().get(0).getMotivo().contains("email"));
    }

    // ------------------------------------------------------------------ //
    //  Caso: FALLO — codigo duplicado dentro del mismo CSV                //
    // ------------------------------------------------------------------ //

    @Test
    void detectaCodigoDuplicado() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,Juana,Perez,jperez@tecsup.edu.pe,Software,2024-1,A\n"
                + "2024001,Juana,Perez,jperez@tecsup.edu.pe,Software,2024-1,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.findByCodigo(anyString())).thenReturn(java.util.Optional.empty());
        when(studentRepositoryPort.existsByEmail(anyString())).thenReturn(false);
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(2, reporte.getTotalProcesados());
        assertEquals(1, reporte.getGuardados());
        assertEquals(1, reporte.getErrores());
        assertTrue(reporte.getDetalleErrores().get(0).getMotivo().contains("duplicado en el archivo"));
    }

    // ------------------------------------------------------------------ //
    //  Caso: FALLO — campos obligatorios vacíos                           //
    // ------------------------------------------------------------------ //

    @Test
    void detectaCamposVacios() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,,Perez,jperez@tecsup.edu.pe,Software,2024-1,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(1, reporte.getErrores());
        assertFalse(reporte.isExitoso());
        assertTrue(reporte.getDetalleErrores().get(0).getMotivo().contains("obligatorios"));
    }

    // ------------------------------------------------------------------ //
    //  Caso: FALLO — email con dominio incorrecto                         //
    // ------------------------------------------------------------------ //

    @Test
    void detectaEmailConDominioInvalido() {
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024003,Carlos,Ruiz,cruiz@gmail.com,Software,2024-1,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertEquals(1, reporte.getErrores());
        assertFalse(reporte.isExitoso());
        assertTrue(reporte.getDetalleErrores().get(0).getMotivo().contains("inválido")
                || reporte.getDetalleErrores().get(0).getMotivo().contains("Email"));
    }

    // ------------------------------------------------------------------ //
    //  Plantilla                                                          //
    // ------------------------------------------------------------------ //

    @Test
    void generarPlantillaIncluyeCabeceraCorrecta() {
        byte[] plantilla = csvService.generarPlantilla();
        String texto = new String(plantilla, StandardCharsets.UTF_8);

        assertTrue(texto.startsWith("codigo,nombre,apellido,email,carrera,semestre,grupo"));
    }

    // ------------------------------------------------------------------ //
    //  REQUERIMIENTO 3: Suspensión temporal y reactivación en CSV         //
    // ------------------------------------------------------------------ //

    @Test
    void unAlumnoQueFaltaEnCsvQuedaSuspendido() {
        // En BD existen Ana y Pedro
        Alumno ana = Alumno.builder()
                .id(1L)
                .codigo("ALU_ANA")
                .nombre("Ana")
                .apellido("Perez")
                .email("ana@tecsup.edu.pe")
                .carrera("Software")
                .semestre("2026-1")
                .grupo("A")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        Alumno pedro = Alumno.builder()
                .id(2L)
                .codigo("ALU_PEDRO")
                .nombre("Pedro")
                .apellido("Gomez")
                .email("pedro@tecsup.edu.pe")
                .carrera("Software")
                .semestre("2026-1")
                .grupo("A")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        // El nuevo CSV solo trae a Ana
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,2026-1,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.findByCodigo("ALU_ANA")).thenReturn(java.util.Optional.of(ana));
        when(studentRepositoryPort.findAll()).thenReturn(List.of(ana, pedro));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertTrue(reporte.isExitoso());
        assertEquals(1, reporte.getGuardados());
        assertEquals(1, reporte.getSuspendidos());
        assertEquals(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO, ana.getEstado());
        assertEquals(com.tecsup.smre.student.domain.model.EstadoAlumno.SUSPENDIDO, pedro.getEstado());
    }

    @Test
    void alumnoSuspendidoQueReapareceEnCsvVuelveAEstarActivoConSuHistorial() {
        // Pedro estaba previamente suspendido
        Alumno pedro = Alumno.builder()
                .id(99L)
                .codigo("ALU_PEDRO")
                .nombre("Pedro")
                .apellido("Gomez")
                .email("pedro@tecsup.edu.pe")
                .carrera("Mecanica")
                .semestre("IV")
                .grupo("A")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.SUSPENDIDO)
                .tutorId(5L)
                .build();

        // Reaparece en el CSV del ciclo V
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_PEDRO,Pedro,Gomez,pedro@tecsup.edu.pe,Mecanica,V,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.findByCodigo("ALU_PEDRO")).thenReturn(java.util.Optional.of(pedro));
        when(studentRepositoryPort.findAll()).thenReturn(List.of(pedro));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertTrue(reporte.isExitoso());
        assertEquals(1, reporte.getGuardados());
        assertEquals(0, reporte.getSuspendidos());
        assertEquals(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO, pedro.getEstado());
        assertEquals(99L, pedro.getId(), "Conserva el mismo ID e historial");
        assertEquals("V", pedro.getSemestre());
        assertNull(pedro.getTutorId(), "Vuelve a alumno normal con tutoria regular de su carrera");
    }

    @Test
    void alumnoEspecialConAsignacionVigenteNoSeSuspende() {
        // Pedro está como Alumno Especial con asignación vigente para el ciclo V
        Alumno pedroEspecial = Alumno.builder()
                .id(2L)
                .codigo("ESP_PEDRO")
                .nombre("Pedro")
                .apellido("Gomez")
                .email("pedro@tecsup.edu.pe")
                .carrera("Mecanica")
                .semestre("Ciclo V")
                .grupo("Especial")
                .tutorId(10L) // Asignado a tutor
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        // El CSV es del ciclo V con otros alumnos normales
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,V,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        Alumno ana = Alumno.builder()
                .id(1L)
                .codigo("ALU_ANA")
                .nombre("Ana")
                .apellido("Perez")
                .email("ana@tecsup.edu.pe")
                .carrera("Software")
                .semestre("V")
                .grupo("A")
                .build();

        when(studentRepositoryPort.findByCodigo("ALU_ANA")).thenReturn(java.util.Optional.of(ana));
        when(studentRepositoryPort.findAll()).thenReturn(List.of(ana, pedroEspecial));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertTrue(reporte.isExitoso());
        assertEquals(0, reporte.getSuspendidos(), "Pedro especial tiene asignacion vigente, no se suspende");
        assertEquals(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO, pedroEspecial.getEstado());
    }

    @Test
    void alumnoEspecialCuyaAsignacionTerminoYNoEstaEnCsvQuedaSuspendido() {
        // Pedro era Alumno Especial pero su asignación era de 'Ciclo IV'
        Alumno pedroEspecialExpirado = Alumno.builder()
                .id(2L)
                .codigo("ESP_PEDRO")
                .nombre("Pedro")
                .apellido("Gomez")
                .email("pedro@tecsup.edu.pe")
                .carrera("Mecanica")
                .semestre("IV")
                .grupo("Especial")
                .tutorId(10L)
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        // El nuevo CSV es del ciclo V
        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,V,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        Alumno ana = Alumno.builder()
                .id(1L)
                .codigo("ALU_ANA")
                .nombre("Ana")
                .apellido("Perez")
                .email("ana@tecsup.edu.pe")
                .carrera("Software")
                .semestre("V")
                .grupo("A")
                .build();

        when(studentRepositoryPort.findByCodigo("ALU_ANA")).thenReturn(java.util.Optional.of(ana));
        when(studentRepositoryPort.findAll()).thenReturn(List.of(ana, pedroEspecialExpirado));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertTrue(reporte.isExitoso());
        assertEquals(1, reporte.getSuspendidos(), "Al terminar la vigencia y no estar en el CSV, queda suspendido");
        assertEquals(com.tecsup.smre.student.domain.model.EstadoAlumno.SUSPENDIDO, pedroEspecialExpirado.getEstado());
    }

    @Test
    void alumnoQueRepiteCicloConTutoriaEnCsvNuncaSeSuspende() {
        // Marta no aprobó Tutoría ni otros cursos. Repite ciclo IV y está en el CSV de ciclo IV
        Alumno marta = Alumno.builder()
                .id(3L)
                .codigo("ALU_MARTA")
                .nombre("Marta")
                .apellido("Diaz")
                .email("marta@tecsup.edu.pe")
                .carrera("Software")
                .semestre("IV")
                .grupo("A")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_MARTA,Marta,Diaz,marta@tecsup.edu.pe,Software,IV,A\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        when(studentRepositoryPort.findByCodigo("ALU_MARTA")).thenReturn(java.util.Optional.of(marta));
        when(studentRepositoryPort.findAll()).thenReturn(List.of(marta));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        CsvUploadResponseDto reporte = csvService.cargar(file);

        assertTrue(reporte.isExitoso());
        assertEquals(0, reporte.getSuspendidos());
        assertEquals(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO, marta.getEstado());
    }

    @Test
    void previewCsvCalculaResumenSinPersistirNada() {
        Alumno exist = Alumno.builder()
                .id(1L)
                .codigo("2024001")
                .email("jperez@tecsup.edu.pe")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        Alumno aSuspender = Alumno.builder()
                .id(2L)
                .codigo("2024999")
                .email("otro@tecsup.edu.pe")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        when(studentRepositoryPort.findByCodigo("2024001")).thenReturn(java.util.Optional.of(exist));
        when(studentRepositoryPort.findByCodigo("2024002")).thenReturn(java.util.Optional.empty());
        when(studentRepositoryPort.existsByEmail("nuevo@tecsup.edu.pe")).thenReturn(false);
        when(studentRepositoryPort.findAll()).thenReturn(List.of(exist, aSuspender));

        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,Juana,Perez,jperez@tecsup.edu.pe,Software,2024-1,A\n" // actualizacion
                + "2024002,Nuevo,Alumno,nuevo@tecsup.edu.pe,Software,2024-1,B\n" // nuevo
                + "2024003,Invalido,SinEmail,,Software,2024-1,C\n"; // error

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        var preview = csvService.preview(file);

        assertEquals(3, preview.getTotalFilas());
        assertEquals(1, preview.getActualizados());
        assertEquals(1, preview.getNuevos());
        assertEquals(1, preview.getErrores());
        assertEquals(1, preview.getSuspendidos(), "aSuspender no está en el CSV y debe contarse como suspendido");
        assertNotNull(preview.getNoCoincidentes());
        assertEquals(1, preview.getNoCoincidentes().size(), "El alumno nuevo debe figurar en noCoincidentes para decisión del admin");

        // Verificar que NUNCA se llamó a saveAll ni save durante el preview
        verify(studentRepositoryPort, never()).saveAll(any());
        verify(studentRepositoryPort, never()).save(any());
    }

    @Test
    void cargaConPermitirNuevosFalseSoloCorrigeExistentes() {
        Alumno exist = Alumno.builder()
                .id(1L)
                .codigo("2024001")
                .nombre("Juana")
                .email("jperez@tecsup.edu.pe")
                .carrera("Software")
                .semestre("2024-1")
                .grupo("A")
                .estado(com.tecsup.smre.student.domain.model.EstadoAlumno.ACTIVO)
                .build();

        when(studentRepositoryPort.findByCodigo("2024001")).thenReturn(java.util.Optional.of(exist));
        when(studentRepositoryPort.findByCodigo("2024002")).thenReturn(java.util.Optional.empty());
        when(studentRepositoryPort.findAll()).thenReturn(List.of(exist));
        when(studentRepositoryPort.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        String contenido = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "2024001,Juana Corregida,Perez,jperez@tecsup.edu.pe,Software,2024-2,B\n" // actualizacion
                + "2024002,Nuevo,NoCreado,nuevo@tecsup.edu.pe,Software,2024-1,B\n"; // no coincidente

        MockMultipartFile file = new MockMultipartFile(
                "file", "alumnos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));

        // permitirNuevos = false -> Solo actualiza los existentes
        var reporte = csvService.cargar(file, false);

        assertEquals(1, reporte.getActualizados());
        assertEquals(0, reporte.getNuevos());
        assertEquals("Juana Corregida", exist.getNombre());
        assertEquals("B", exist.getGrupo());
        assertEquals("2024-2", exist.getSemestre());
    }
}