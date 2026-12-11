package com.tecsup.smre.user.infrastructure.config;

import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.auth.domain.service.RoleAssignmentService;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import com.tecsup.smre.user.domain.service.TutorService;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.PasswordEncoderAdapter;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.TutorRepositoryAdapter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class TutorConfig {

    @Bean
    public TutorRepositoryPort tutorRepositoryPort(JpaTutorRepository jpaTutorRepository) {
        return new TutorRepositoryAdapter(jpaTutorRepository);
    }

    @Bean
    public PasswordEncoderPort tutorPasswordEncoderPort(PasswordEncoder passwordEncoder) {
        return new PasswordEncoderAdapter(passwordEncoder);
    }

    @Autowired(required = false)
    private EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort;

    @Bean
    public TutorService tutorService(TutorRepositoryPort tutorRepositoryPort,
                                     PasswordEncoderPort tutorPasswordEncoderPort,
                                     UsuarioRepositoryPort usuarioRepositoryPort,
                                     RoleAssignmentService roleAssignmentService) {
        return new TutorService(tutorRepositoryPort, tutorPasswordEncoderPort, usuarioRepositoryPort, roleAssignmentService, emailMatriculadoRepositoryPort);
    }
}