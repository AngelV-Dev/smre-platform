package com.tecsup.smre.interview.application.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.interview.application.dto.AlumnoRiesgoDto;
import com.tecsup.smre.interview.application.dto.GuardarEntrevistaDto;
import com.tecsup.smre.interview.application.port.out.EntrevistaRepositoryPort;
import com.tecsup.smre.interview.domain.model.Severidad;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EntrevistaServiceTutorFilterTest {

    @Mock
    private EntrevistaRepositoryPort entrevistaRepo;

    @Mock
    private StudentRepositoryPort studentRepo;

    @Mock
    private UsuarioRepositoryPort usuarioRepo;

    @Mock
    private AssignmentRepositoryPort assignmentRepo;

    @Mock
    private TutorRepositoryPort tutorRepo;

    private PeriodoAcademicoService periodoAcademicoService;
    private EntrevistaService service;

    private final Long TUTOR_USER_ID = 10L;
    private final String TUTOR_EMAIL = "profesor.tutor@tecsup.edu.pe";

    @BeforeEach
    void setUp() {
        periodoAcademicoService = new PeriodoAcademicoService(); // Periodo activo default: 2026-II
        service = new EntrevistaService(entrevistaRepo, studentRepo, usuarioRepo, assignmentRepo, tutorRepo, periodoAcademicoService);

        Usuario usuarioTutor = Usuario.builder()
                .id(TUTOR_USER_ID)
                .email(TUTOR_EMAIL)
                .nombre("Profesor Tutor")
                .rol(Role.TUTOR)
                .build();

        lenient().when(usuarioRepo.findByEmail(TUTOR_EMAIL)).thenReturn(Optional.of(usuarioTutor));
        lenient().when(tutorRepo.findAll()).thenReturn(List.of(
                Tutor.builder().id(TUTOR_USER_ID).email(TUTOR_EMAIL).build()
        ));

        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getName()).thenReturn(TUTOR_EMAIL);
        SecurityContext secCtx = mock(SecurityContext.class);
        lenient().when(secCtx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(secCtx);
    }

    @Test
    @DisplayName("C2: Tutor con ciclo y grupo asignados NO ve alumnos de otro ciclo ni de otro grupo ni de otro periodo")
    void tutorConCicloYGrupoAsignados_noVeAlumnosDeOtroCicloNiDeOtroGrupo() {
        // Tutor tiene asignado en periodo activo 2026-II: Software, Ciclo IV, Grupo A
        Assignment asg = Assignment.builder()
                .id(1L)
                .tutorId(TUTOR_USER_ID)
                .periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software")
                .ciclo("IV")
                .grupo("A")
                .build();

        when(assignmentRepo.findAll()).thenReturn(List.of(asg));

        Alumno alumnoCorrecto = Alumno.builder()
                .id(1L)
                .nombre("Alumno").apellido("Correcto")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("IV")
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno alumnoOtroCiclo = Alumno.builder()
                .id(2L)
                .nombre("Alumno").apellido("Otro Ciclo")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("III") // Ciclo diferente
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno alumnoOtroGrupo = Alumno.builder()
                .id(3L)
                .nombre("Alumno").apellido("Otro Grupo")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("IV")
                .grupo("B") // Grupo diferente
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno alumnoOtraCarrera = Alumno.builder()
                .id(4L)
                .nombre("Alumno").apellido("Otra Carrera")
                .carrera("Redes y Comunicaciones") // Carrera diferente
                .semestre("IV")
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno alumnoOtroPeriodo = Alumno.builder()
                .id(5L)
                .nombre("Carlos").apellido("Duplicado Test")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("2024-1") // Periodo diferente (no activo)
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepo.findAll()).thenReturn(List.of(
                alumnoCorrecto, alumnoOtroCiclo, alumnoOtroGrupo, alumnoOtraCarrera, alumnoOtroPeriodo
        ));
        lenient().when(entrevistaRepo.findByAlumnoId(anyString())).thenReturn(Collections.emptyList());

        List<AlumnoRiesgoDto> resultado = service.getAlumnosTutor();

        // Solo debe ver al alumno correcto (mismo periodo, carrera, ciclo y grupo)
        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getId()).isEqualTo(1L);
        assertThat(resultado.get(0).getNombre()).isEqualTo("Alumno");
        assertThat(resultado.get(0).getApellido()).isEqualTo("Correcto");
    }

    @Test
    @DisplayName("C2: Tutor con grupos de varias carreras ve solo los alumnos de sus grupos específicos")
    void tutorConGruposDeVariasCarreras_veSoloLosDeSusGrupos() {
        // Tutor tiene 2 asignaciones en 2026-II:
        // 1) Software, Ciclo IV, Grupo A
        // 2) Redes, Ciclo II, Grupo B
        Assignment asgSoftware = Assignment.builder()
                .id(1L)
                .tutorId(TUTOR_USER_ID)
                .periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software")
                .ciclo("IV")
                .grupo("A")
                .build();

        Assignment asgRedes = Assignment.builder()
                .id(2L)
                .tutorId(TUTOR_USER_ID)
                .periodo("2026-II")
                .especialidad("Redes y Comunicaciones")
                .ciclo("II")
                .grupo("B")
                .build();

        when(assignmentRepo.findAll()).thenReturn(List.of(asgSoftware, asgRedes));

        Alumno alSoftwareIVA = Alumno.builder()
                .id(101L).carrera("Diseño y Desarrollo de Software").semestre("IV").grupo("A").estado(EstadoAlumno.ACTIVO).build();
        Alumno alSoftwareIVB = Alumno.builder()
                .id(102L).carrera("Diseño y Desarrollo de Software").semestre("IV").grupo("B").estado(EstadoAlumno.ACTIVO).build(); // No es su grupo
        Alumno alSoftwareIIIA = Alumno.builder()
                .id(103L).carrera("Diseño y Desarrollo de Software").semestre("III").grupo("A").estado(EstadoAlumno.ACTIVO).build(); // No es su ciclo

        Alumno alRedesIIB = Alumno.builder()
                .id(201L).carrera("Redes y Comunicaciones").semestre("II").grupo("B").estado(EstadoAlumno.ACTIVO).build();
        Alumno alRedesIIA = Alumno.builder()
                .id(202L).carrera("Redes y Comunicaciones").semestre("II").grupo("A").estado(EstadoAlumno.ACTIVO).build(); // No es su grupo
        Alumno alRedesIVB = Alumno.builder()
                .id(203L).carrera("Redes y Comunicaciones").semestre("IV").grupo("B").estado(EstadoAlumno.ACTIVO).build(); // No es su ciclo

        when(studentRepo.findAll()).thenReturn(List.of(
                alSoftwareIVA, alSoftwareIVB, alSoftwareIIIA,
                alRedesIIB, alRedesIIA, alRedesIVB
        ));
        lenient().when(entrevistaRepo.findByAlumnoId(anyString())).thenReturn(Collections.emptyList());

        List<AlumnoRiesgoDto> resultado = service.getAlumnosTutor();

        // Debe ver únicamente a alSoftwareIVA (101) y alRedesIIB (201)
        List<Long> idsVisibles = resultado.stream().map(AlumnoRiesgoDto::getId).toList();
        assertThat(idsVisibles).containsExactlyInAnyOrder(101L, 201L);
    }

    @Test
    @DisplayName("C2: Alumno Especial asignado directamente al tutor_id es visible solo para su tutor y ningún otro")
    void alumnoEspecial_asignadoDirectamenteAlTutor_esVisible() {
        Assignment asgTutor = Assignment.builder()
                .id(1L).tutorId(TUTOR_USER_ID).periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software").ciclo("IV").grupo("A").build();
        when(assignmentRepo.findAll()).thenReturn(List.of(asgTutor));

        Alumno especialPropio = Alumno.builder()
                .id(301L)
                .nombre("Alumno").apellido("Especial Propio")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("IV")
                .grupo("A")
                .tutorId(TUTOR_USER_ID) // Asignado directamente a este tutor
                .estado(EstadoAlumno.ACTIVO)
                .build();

        Alumno especialAjeno = Alumno.builder()
                .id(302L)
                .nombre("Alumno").apellido("Especial Ajeno")
                .carrera("Diseño y Desarrollo de Software")
                .semestre("IV")
                .grupo("A")
                .tutorId(999L) // Asignado a otro tutor: aunque coincida carrera/ciclo/grupo, NO debe verse
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepo.findAll()).thenReturn(List.of(especialPropio, especialAjeno));
        lenient().when(entrevistaRepo.findByAlumnoId(anyString())).thenReturn(Collections.emptyList());

        List<AlumnoRiesgoDto> resultado = service.getAlumnosTutor();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getId()).isEqualTo(301L);
    }

    @Test
    @DisplayName("C2: iniciarEntrevista por URL con alumno que no es de sus grupos lanza AccessDeniedException (403)")
    void iniciarEntrevista_alumnoFueraDeGrupos_lanzaAccessDenied() {
        Assignment asg = Assignment.builder()
                .id(1L)
                .tutorId(TUTOR_USER_ID)
                .periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software")
                .ciclo("IV")
                .grupo("A")
                .build();

        when(assignmentRepo.findAll()).thenReturn(List.of(asg));

        Alumno alumnoAjeno = Alumno.builder()
                .id(999L)
                .carrera("Diseño y Desarrollo de Software")
                .semestre("III") // Fuera de su ciclo asignado
                .grupo("A")
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepo.findAll()).thenReturn(List.of(alumnoAjeno));

        assertThatThrownBy(() -> service.iniciarEntrevista(999L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("No tienes acceso a este alumno");
    }

    @Test
    @DisplayName("C2: POST /entrevistas con alumno que no es de sus grupos lanza AccessDeniedException (403)")
    void guardarEntrevista_alumnoFueraDeGrupos_lanzaAccessDenied() {
        Assignment asg = Assignment.builder()
                .id(1L)
                .tutorId(TUTOR_USER_ID)
                .periodo("2026-II")
                .especialidad("Diseño y Desarrollo de Software")
                .ciclo("IV")
                .grupo("A")
                .build();

        when(assignmentRepo.findAll()).thenReturn(List.of(asg));

        Alumno alumnoAjeno = Alumno.builder()
                .id(888L)
                .carrera("Diseño y Desarrollo de Software")
                .semestre("IV")
                .grupo("B") // Fuera de su grupo asignado
                .estado(EstadoAlumno.ACTIVO)
                .build();

        when(studentRepo.findAll()).thenReturn(List.of(alumnoAjeno));

        GuardarEntrevistaDto dto = new GuardarEntrevistaDto();
        dto.setAlumnoId(888L);
        dto.setRespuestas(List.of(Severidad.BAJO, Severidad.BAJO, Severidad.BAJO, Severidad.BAJO, Severidad.BAJO, Severidad.BAJO));

        assertThatThrownBy(() -> service.guardarEntrevista(dto))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("No tienes acceso a este alumno");
    }
}
