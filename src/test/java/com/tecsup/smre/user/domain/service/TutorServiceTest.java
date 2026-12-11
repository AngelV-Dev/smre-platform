package com.tecsup.smre.user.domain.service;

import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.auth.domain.service.RoleAssignmentService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.user.application.dto.request.EditarTutorRequest;
import com.tecsup.smre.user.application.dto.request.TutorRequest;
import com.tecsup.smre.user.application.dto.response.TutorResponse;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TutorServiceTest {

    @Test
    void actualizarNormalizaCarrerasYPermiteQuitarTodas() {
        TutorRepositoryPort tutorRepository = mock(TutorRepositoryPort.class);
        Tutor tutor = Tutor.builder()
                .id(1L)
                .nombre("Tutor")
                .apellido("Prueba")
                .email("tutor@tecsup.edu.pe")
                .telefono("999999999")
                .rol(Role.TUTOR)
                .carreras(List.of("Anterior"))
                .build();
        when(tutorRepository.findById(1L)).thenReturn(Optional.of(tutor));
        when(tutorRepository.save(any(Tutor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TutorService service = new TutorService(
                tutorRepository,
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class));
        EditarTutorRequest request = new EditarTutorRequest(
                "Tutor", "Prueba", "999999999", null, List.of(" Software ", "software"));

        var response = service.actualizar(1L, request);

        assertEquals(List.of("Software"), response.getCarreras());
        assertTrue(response.isCarrerasConfiguradas());

        request.setCarreras(List.of());
        response = service.actualizar(1L, request);

        assertEquals(List.of(), response.getCarreras());
        assertTrue(response.isCarrerasConfiguradas());
    }

    @Test
    @DisplayName("Crear tutor sin correo debe lanzar BadRequestException")
    void crearSinEmailLanzaExcepcion() {
        TutorService service = new TutorService(
                mock(TutorRepositoryPort.class),
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class),
                mock(EmailMatriculadoRepositoryPort.class));

        TutorRequest req = new TutorRequest("Ana", "Gomez", null, null, "987654321", Role.TUTOR);
        assertThrows(BadRequestException.class, () -> service.crear(req));
    }

    @Test
    @DisplayName("Crear tutor con correo no matriculado debe lanzar BadRequestException")
    void crearConEmailNoMatriculadoLanzaExcepcion() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("no.matriculado@tecsup.edu.pe")).thenReturn(false);

        TutorService service = new TutorService(
                mock(TutorRepositoryPort.class),
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class),
                emailRepo);

        TutorRequest req = new TutorRequest("Ana", "Gomez", "no.matriculado@tecsup.edu.pe", null, "987654321", Role.TUTOR);
        BadRequestException ex = assertThrows(BadRequestException.class, () -> service.crear(req));
        assertTrue(ex.getMessage().contains("no está matriculado"));
    }

    @Test
    @DisplayName("Crear tutor con correo ya registrado en tutores debe lanzar BadRequestException")
    void crearConEmailYaRegistradoEnTutoresLanzaExcepcion() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("ya.existe@tecsup.edu.pe")).thenReturn(true);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        when(tutorRepo.existsByEmail("ya.existe@tecsup.edu.pe")).thenReturn(true);

        TutorService service = new TutorService(
                tutorRepo,
                mock(PasswordEncoderPort.class),
                mock(UsuarioRepositoryPort.class),
                mock(RoleAssignmentService.class),
                emailRepo);

        TutorRequest req = new TutorRequest("Ana", "Gomez", "ya.existe@tecsup.edu.pe", null, "987654321", Role.TUTOR);
        assertThrows(BadRequestException.class, () -> service.crear(req));
    }

    @Test
    @DisplayName("Crear tutor con correo matriculado y no usado crea perfil correctamente")
    void crearConEmailMatriculadoValidoTieneExito() {
        EmailMatriculadoRepositoryPort emailRepo = mock(EmailMatriculadoRepositoryPort.class);
        when(emailRepo.existsByEmail("docente@tecsup.edu.pe")).thenReturn(true);
        TutorRepositoryPort tutorRepo = mock(TutorRepositoryPort.class);
        when(tutorRepo.existsByEmail("docente@tecsup.edu.pe")).thenReturn(false);
        when(tutorRepo.save(any(Tutor.class))).thenAnswer(i -> {
            Tutor t = i.getArgument(0);
            t.setId(10L);
            return t;
        });

        UsuarioRepositoryPort usuarioRepo = mock(UsuarioRepositoryPort.class);
        when(usuarioRepo.findByEmail("docente@tecsup.edu.pe")).thenReturn(Optional.empty());

        PasswordEncoderPort passwordEncoder = mock(PasswordEncoderPort.class);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPass");

        TutorService service = new TutorService(
                tutorRepo,
                passwordEncoder,
                usuarioRepo,
                mock(RoleAssignmentService.class),
                emailRepo);

        TutorRequest req = new TutorRequest("Ana", "Gomez", "docente@tecsup.edu.pe", null, "987654321", Role.TUTOR);
        TutorResponse res = service.crear(req);

        assertNotNull(res);
        assertEquals("docente@tecsup.edu.pe", res.getEmail());
        assertEquals("Ana", res.getNombre());
        verify(usuarioRepo).save(any(Usuario.class));
        verify(tutorRepo).save(any(Tutor.class));
    }
}
