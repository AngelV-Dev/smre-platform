package com.tecsup.smre.security;

import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Slf4j
@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public OAuth2LoginSuccessHandler(UsuarioRepositoryPort usuarioRepositoryPort,
                                      EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort,
                                      JwtTokenProvider jwtTokenProvider) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.emailMatriculadoRepositoryPort = emailMatriculadoRepositoryPort;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException {

        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String rawEmail = oauthUser.getAttribute("email");

        log.info("Login con Google recibido para el correo: {}", rawEmail);

        if (rawEmail == null || rawEmail.isBlank()) {
            redirectWithError(response, "token_faltante");
            return;
        }

        String email = rawEmail.trim().toLowerCase();

        // 1. Validar dominio institucional
        if (!email.endsWith("@tecsup.edu.pe")) {
            log.warn("Intento de login con dominio no permitido: {}", email);
            redirectWithError(response, "dominio_no_autorizado");
            return;
        }

        // 2. Validar que el correo esté matriculado en la tabla emails_matriculados
        if (emailMatriculadoRepositoryPort != null && !emailMatriculadoRepositoryPort.existsByEmail(email)) {
            log.warn("Correo no matriculado en emails_matriculados: {}", email);
            redirectWithError(response, "correo_no_matriculado");
            return;
        }

        // 3. Validar que tenga un perfil creado en la tabla usuarios
        Optional<Usuario> usuarioOpt = usuarioRepositoryPort.findByEmail(email);

        if (usuarioOpt.isEmpty()) {
            log.warn("Correo institucional no tiene perfil registrado en el sistema: {}", email);
            redirectWithError(response, "usuario_no_registrado");
            return;
        }

        Usuario usuario = usuarioOpt.get();

        // 4. Validar que el perfil esté activo
        if (!usuario.isActivo()) {
            log.warn("Usuario inactivo intentó acceder: {}", email);
            redirectWithError(response, "usuario_inactivo");
            return;
        }

        if (usuario.getRol() == null) {
            log.warn("Usuario {} no tiene rol asignado", email);
            redirectWithError(response, "usuario_no_registrado");
            return;
        }

        String token = jwtTokenProvider.generateToken(usuario);

        String destino = switch (usuario.getRol()) {
            case ADMIN, ADMIN_TUTOR -> "/admin/dashboard";
            case TUTOR -> "/admin/entrevistas";
        };

        String redirectUrl = frontendUrl + "/oauth-callback"
                + "?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                + "&redirect=" + URLEncoder.encode(destino, StandardCharsets.UTF_8);

        response.sendRedirect(redirectUrl);
    }

    private void redirectWithError(HttpServletResponse response, String errorCode) throws IOException {
        response.sendRedirect(frontendUrl + "/login?error=" + errorCode);
    }
}