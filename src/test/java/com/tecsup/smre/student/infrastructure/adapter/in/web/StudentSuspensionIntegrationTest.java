package com.tecsup.smre.student.infrastructure.adapter.in.web;

import com.tecsup.smre.assignment.infrastructure.persistence.entity.AsignacionEntity;
import com.tecsup.smre.assignment.infrastructure.persistence.repository.AsignacionJpaRepository;
import com.tecsup.smre.interview.domain.model.NivelRiesgo;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:suspension_test_db;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
public class StudentSuspensionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaAlumnoRepository jpaAlumnoRepository;

    @Autowired
    private EntrevistaJpaRepository entrevistaJpaRepository;

    @Autowired
    private AsignacionJpaRepository asignacionJpaRepository;

    @BeforeEach
    void setUp() {
        entrevistaJpaRepository.deleteAll();
        asignacionJpaRepository.deleteAll();
        jpaAlumnoRepository.deleteAll();
    }

    @Test
    @WithMockUser(username = "admin@tecsup.edu.pe", roles = {"ADMIN"})
    void flujoCompletoSuspensionReactivacionAlumnoEspecialEHistorial() throws Exception {
        // 1. Cargar CSV Inicial con 3 alumnos: Ana, Luis y Pedro (Ciclo IV)
        String csvCiclo4 = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,IV,A\n"
                + "ALU_LUIS,Luis,Ramos,luis@tecsup.edu.pe,Software,IV,A\n"
                + "ALU_PEDRO,Pedro,Gomez,pedro@tecsup.edu.pe,Mecanica,IV,A\n";

        MockMultipartFile fileCiclo4 = new MockMultipartFile(
                "file", "ciclo4.csv", "text/csv", csvCiclo4.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/admin/csv").file(fileCiclo4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.guardados").value(3))
                .andExpect(jsonPath("$.data.suspendidos").value(0));

        AlumnoEntity pedro = jpaAlumnoRepository.findByCodigo("ALU_PEDRO").orElseThrow();
        assertEquals(EstadoAlumno.ACTIVO, pedro.getEstado());

        // 2. Pedro tiene entrevistas registradas en su historial
        EntrevistaEntity entrevista1 = EntrevistaEntity.builder()
                .alumnoId(pedro.getId().toString())
                .alumnoNombre(pedro.getNombre())
                .alumnoApellido(pedro.getApellido())
                .tutorId("1")
                .tutorNombre("Tutor Juan")
                .fecha(LocalDateTime.now().minusDays(30))
                .nivelRiesgo(NivelRiesgo.BAJO)
                .puntajeTotal(6)
                .recomendacion("Continuar seguimiento")
                .build();
        entrevistaJpaRepository.save(entrevista1);

        assertEquals(1, entrevistaJpaRepository.findByAlumnoId(pedro.getId().toString()).size());

        // 3. Llega nuevo CSV de Ciclo V con Ana y Luis (Pedro NO aparece porque aprobó tutoría pero debe cursos)
        String csvCiclo5 = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,V,A\n"
                + "ALU_LUIS,Luis,Ramos,luis@tecsup.edu.pe,Software,V,A\n";

        MockMultipartFile fileCiclo5 = new MockMultipartFile(
                "file", "ciclo5.csv", "text/csv", csvCiclo5.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/admin/csv").file(fileCiclo5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.guardados").value(2))
                .andExpect(jsonPath("$.data.suspendidos").value(1));

        // Verificar que Pedro pasa a SUSPENDIDO
        AlumnoEntity pedroSuspendido = jpaAlumnoRepository.findByCodigo("ALU_PEDRO").orElseThrow();
        assertEquals(EstadoAlumno.SUSPENDIDO, pedroSuspendido.getEstado(), "Pedro debe estar en suspension temporal");

        // Verificar que el historial de Pedro está intacto
        assertEquals(1, entrevistaJpaRepository.findByAlumnoId(pedroSuspendido.getId().toString()).size());

        // 4. Verificar que en la lista normal (GET /api/v1/students), Pedro NO aparece
        mockMvc.perform(get("/api/v1/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[?(@.codigo == 'ALU_PEDRO')]").doesNotExist())
                .andExpect(jsonPath("$.data[?(@.codigo == 'ALU_ANA')]").exists())
                .andExpect(jsonPath("$.data[?(@.codigo == 'ALU_LUIS')]").exists());

        // Y consultando con ?estado=SUSPENDIDO, Pedro SÍ aparece
        mockMvc.perform(get("/api/v1/students?estado=SUSPENDIDO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].codigo").value("ALU_PEDRO"));

        // 5. El Admin asigna a Pedro como Alumno Especial en Ciclo V con un tutor asignado en el periodo activo
        asignacionJpaRepository.save(AsignacionEntity.builder()
                .tutorId(1L)
                .tutorNombre("Tutor Juan")
                .periodo("2026-II")
                .especialidad("Mecanica")
                .ciclo("V")
                .grupo("A")
                .secciones("A")
                .build());

        String jsonAlumnoEspecial = """
                {
                    "carreraReal": "Mecanica",
                    "carreraTutoria": "Mecanica",
                    "ciclo": "V",
                    "seccion": "A"
                }
                """;

        mockMvc.perform(post("/api/v1/students/" + pedro.getId() + "/asignar-especial")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonAlumnoEspecial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estado").value("ACTIVO"));

        // Pedro vuelve a estar ACTIVO y conserva su ID e historial
        AlumnoEntity pedroEspecial = jpaAlumnoRepository.findByCodigo("ALU_PEDRO").orElseThrow();
        assertEquals(pedro.getId(), pedroEspecial.getId(), "Conserva el mismo ID");
        assertEquals(EstadoAlumno.ACTIVO, pedroEspecial.getEstado(), "Se reactivo como alumno especial");
        assertEquals(1L, pedroEspecial.getTutorId());
        assertEquals("V", pedroEspecial.getCicloTutoria());
        assertEquals("A", pedroEspecial.getSeccionTutoria());
        assertEquals(1, entrevistaJpaRepository.findByAlumnoId(pedroEspecial.getId().toString()).size(), "Conserva su historial");

        // 6. Si se vuelve a subir el CSV del Ciclo V, Pedro como Alumno Especial VIGENTE no se suspende
        mockMvc.perform(multipart("/api/admin/csv").file(fileCiclo5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suspendidos").value(0));

        AlumnoEntity pedroSigueActivo = jpaAlumnoRepository.findByCodigo("ALU_PEDRO").orElseThrow();
        assertEquals(EstadoAlumno.ACTIVO, pedroSigueActivo.getEstado(), "Asignacion vigente en el ciclo: NO se suspende");

        // 7. Al siguiente ciclo (Ciclo VI), llega CSV de Ciclo VI y Pedro NO está renovado aún
        String csvCiclo6 = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,VI,A\n"
                + "ALU_LUIS,Luis,Ramos,luis@tecsup.edu.pe,Software,VI,A\n";

        MockMultipartFile fileCiclo6 = new MockMultipartFile(
                "file", "ciclo6.csv", "text/csv", csvCiclo6.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/admin/csv").file(fileCiclo6))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suspendidos").value(1));

        AlumnoEntity pedroVuelveASuspenderse = jpaAlumnoRepository.findByCodigo("ALU_PEDRO").orElseThrow();
        assertEquals(EstadoAlumno.SUSPENDIDO, pedroVuelveASuspenderse.getEstado(), "Al expirar la vigencia queda suspendido");

        // 8. Pedro completa sus cursos y retoma la tutoría normal en el CSV
        String csvPedroRetoma = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ALU_ANA,Ana,Perez,ana@tecsup.edu.pe,Software,VI,A\n"
                + "ALU_LUIS,Luis,Ramos,luis@tecsup.edu.pe,Software,VI,A\n"
                + "ALU_PEDRO,Pedro,Gomez,pedro@tecsup.edu.pe,Mecanica,VI,B\n";

        MockMultipartFile filePedroRetoma = new MockMultipartFile(
                "file", "ciclo6_completo.csv", "text/csv", csvPedroRetoma.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/admin/csv").file(filePedroRetoma))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suspendidos").value(0))
                .andExpect(jsonPath("$.data.guardados").value(3));

        AlumnoEntity pedroNormal = jpaAlumnoRepository.findByCodigo("ALU_PEDRO").orElseThrow();
        assertEquals(pedro.getId(), pedroNormal.getId());
        assertEquals(EstadoAlumno.ACTIVO, pedroNormal.getEstado(), "Reactivado automaticamente en CSV");
        assertNull(pedroNormal.getTutorId(), "Retoma tutoria de su carrera como alumno regular");
        assertEquals("VI", pedroNormal.getSemestre());
        assertEquals(1, entrevistaJpaRepository.findByAlumnoId(pedroNormal.getId().toString()).size(), "Historial intacto");
    }

    @Test
    @WithMockUser(username = "admin@tecsup.edu.pe", roles = {"ADMIN"})
    void cargaMasivaEnMismoCicloConservaCarrerasDeAlumnoEspecial() throws Exception {
        // 1. Cargar CSV Inicial con alumno en Ciclo V
        String csv = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ESP_MARIO,Mario,Vargas,mario@tecsup.edu.pe,Mecanica,V,A\n";

        MockMultipartFile file1 = new MockMultipartFile(
                "file", "ciclo5.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/admin/csv").file(file1))
                .andExpect(status().isOk());

        AlumnoEntity mario = jpaAlumnoRepository.findByCodigo("ESP_MARIO").orElseThrow();

        // 2. Crear asignación activa para (Diseño y Desarrollo de Software, Ciclo 5, Sección A) y asignar a Mario
        asignacionJpaRepository.save(AsignacionEntity.builder()
                .tutorId(5L)
                .tutorNombre("Juan Perez")
                .periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software")
                .ciclo("V")
                .grupo("A")
                .secciones("A")
                .build());

        // Intento en clase SIN tutor (Sección B) -> debe responder 409 Conflict
        String jsonSinTutor = """
                {
                    "carreraReal": "Mecanica",
                    "carreraTutoria": "Diseño y Desarrollo de Software",
                    "ciclo": "V",
                    "seccion": "B"
                }
                """;
        mockMvc.perform(post("/api/v1/students/" + mario.getId() + "/asignar-especial")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonSinTutor))
                .andExpect(status().isConflict());

        // Asignación válida en clase CON tutor (Sección A)
        String jsonEspecial = """
                {
                    "carreraReal": "Mecanica",
                    "carreraTutoria": "Diseño y Desarrollo de Software",
                    "ciclo": "V",
                    "seccion": "A"
                }
                """;

        mockMvc.perform(post("/api/v1/students/" + mario.getId() + "/asignar-especial")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonEspecial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.carreraReal").value("Mecanica"))
                .andExpect(jsonPath("$.data.carreraTutoria").value("Diseño y Desarrollo de Software"))
                .andExpect(jsonPath("$.data.tutorId").value(5))
                .andExpect(jsonPath("$.data.estado").value("ACTIVO"));

        // 3. Volver a subir CSV dentro del MISMO ciclo V (por ejemplo, con actualización de datos)
        String csvMismoCiclo = "codigo,nombre,apellido,email,carrera,semestre,grupo\n"
                + "ESP_MARIO,Mario Alberto,Vargas,mario@tecsup.edu.pe,Mecanica,V,A\n";

        MockMultipartFile fileMismoCiclo = new MockMultipartFile(
                "file", "ciclo5_actualizado.csv", "text/csv", csvMismoCiclo.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/admin/csv").file(fileMismoCiclo))
                .andExpect(status().isOk());

        // 4. Verificar que dentro del mismo ciclo NO se borraron carreraReal ni carreraTutoria
        AlumnoEntity marioActualizado = jpaAlumnoRepository.findByCodigo("ESP_MARIO").orElseThrow();
        assertEquals("Mario Alberto", marioActualizado.getNombre());
        assertEquals("Mecanica", marioActualizado.getCarreraReal(), "NO debe borrar carreraReal dentro del mismo ciclo");
        assertEquals("Diseño y Desarrollo de Software", marioActualizado.getCarreraTutoria(), "NO debe borrar carreraTutoria dentro del mismo ciclo");
        assertEquals("Diseño y Desarrollo de Software", marioActualizado.getCarrera(), "Conserva su carrera de tutoría activa");
        assertEquals(EstadoAlumno.ACTIVO, marioActualizado.getEstado());
    }
}
