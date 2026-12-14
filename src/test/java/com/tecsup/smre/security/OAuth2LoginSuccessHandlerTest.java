package com.tecsup.smre.security;

import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuth2LoginSuccessHandlerTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepositoryPort;

    @Mock
    private EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private Authentication authentication;

    @Mock
    private OAuth2User oauth2User;

    private OAuth2LoginSuccessHandler handler;

    @BeforeEach
    void setUp() {
        handler = new OAuth2LoginSuccessHandler(usuarioRepositoryPort, emailMatriculadoRepositoryPort, jwtTokenProvider);
        ReflectionTestUtils.setField(handler, "frontendUrl", "http://localhost:5173");
        when(authentication.getPrincipal()).thenReturn(oauth2User);
    }

    @Test
    @DisplayName("Email no tecsup.edu.pe debe ser rechazado con dominio_no_autorizado")
    void cuandoEmailNoEsTecsup_redireccionaErrorDominio() throws IOException {
        when(oauth2User.getAttribute("email")).thenReturn("usuario@gmail.com");

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect("http://localhost:5173/login?error=dominio_no_autorizado");
        verify(usuarioRepositoryPort, never()).save(any());
    }

    @Test
    @DisplayName("Email institucional pero no matriculado debe ser rechazado con correo_no_matriculado")
    void cuandoEmailNoMatriculado_redireccionaErrorCorreoNoMatriculado() throws IOException {
        when(oauth2User.getAttribute("email")).thenReturn("no.matriculado@tecsup.edu.pe");
        when(emailMatriculadoRepositoryPort.existsByEmail("no.matriculado@tecsup.edu.pe")).thenReturn(false);

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect("http://localhost:5173/login?error=correo_no_matriculado");
        verify(usuarioRepositoryPort, never()).findByEmail(any());
    }

    @Test
    @DisplayName("Email institucional matriculado pero sin perfil asignado debe rechazar con usuario_no_registrado")
    void cuandoEmailTecsupMatriculadoPeroSinPerfil_redireccionaErrorUsuarioNoRegistrado() throws IOException {
        when(oauth2User.getAttribute("email")).thenReturn("nuevo@tecsup.edu.pe");
        when(emailMatriculadoRepositoryPort.existsByEmail("nuevo@tecsup.edu.pe")).thenReturn(true);
        when(usuarioRepositoryPort.findByEmail("nuevo@tecsup.edu.pe")).thenReturn(Optional.empty());

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect("http://localhost:5173/login?error=usuario_no_registrado");
        verify(usuarioRepositoryPort, never()).save(any());
    }

    @Test
    @DisplayName("Usuario inactivo debe ser rechazado con usuario_inactivo")
    void cuandoUsuarioInactivo_redireccionaErrorUsuarioInactivo() throws IOException {
        Usuario usuario = Usuario.builder()
                .email("inactivo@tecsup.edu.pe")
                .activo(false)
                .rol(Role.TUTOR)
                .build();
        when(oauth2User.getAttribute("email")).thenReturn("inactivo@tecsup.edu.pe");
        when(emailMatriculadoRepositoryPort.existsByEmail("inactivo@tecsup.edu.pe")).thenReturn(true);
        when(usuarioRepositoryPort.findByEmail("inactivo@tecsup.edu.pe")).thenReturn(Optional.of(usuario));

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect("http://localhost:5173/login?error=usuario_inactivo");
        verify(jwtTokenProvider, never()).generateToken(any());
    }

    @Test
    @DisplayName("Admin registrado y activo genera token y redirecciona a dashboard")
    void cuandoAdminValido_generaTokenYRedireccionaDashboard() throws IOException {
        Usuario usuario = Usuario.builder()
                .email("admin@tecsup.edu.pe")
                .activo(true)
                .rol(Role.ADMIN)
                .build();
        when(oauth2User.getAttribute("email")).thenReturn("admin@tecsup.edu.pe");
        when(emailMatriculadoRepositoryPort.existsByEmail("admin@tecsup.edu.pe")).thenReturn(true);
        when(usuarioRepositoryPort.findByEmail("admin@tecsup.edu.pe")).thenReturn(Optional.of(usuario));
        when(jwtTokenProvider.generateToken(usuario)).thenReturn("mock-token-xyz");

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect(argThat(url ->
                url.startsWith("http://localhost:5173/oauth-callback?token=mock-token-xyz")
                        && url.contains("redirect=%2Fadmin%2Fdashboard")
        ));
    }

    @Test
    @DisplayName("Tutor registrado y activo genera token y redirecciona a entrevistas")
    void cuandoTutorValido_generaTokenYRedireccionaEntrevistas() throws IOException {
        Usuario usuario = Usuario.builder()
                .email("tutor@tecsup.edu.pe")
                .activo(true)
                .rol(Role.TUTOR)
                .build();
        when(oauth2User.getAttribute("email")).thenReturn("tutor@tecsup.edu.pe");
        when(emailMatriculadoRepositoryPort.existsByEmail("tutor@tecsup.edu.pe")).thenReturn(true);
        when(usuarioRepositoryPort.findByEmail("tutor@tecsup.edu.pe")).thenReturn(Optional.of(usuario));
        when(jwtTokenProvider.generateToken(usuario)).thenReturn("mock-token-tutor");

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect(argThat(url ->
                url.startsWith("http://localhost:5173/oauth-callback?token=mock-token-tutor")
                        && url.contains("redirect=%2Fadmin%2Fentrevistas")
        ));
    }
}
