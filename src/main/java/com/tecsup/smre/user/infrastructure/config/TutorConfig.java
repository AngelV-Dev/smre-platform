package com.tecsup.smre.user.infrastructure.config;

import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.auth.domain.service.RoleAssignmentService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import com.tecsup.smre.user.domain.service.TutorService;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorPeriodoLogRepository;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorPeriodoRepository;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.PasswordEncoderAdapter;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.TutorPeriodoRepositoryAdapter;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.TutorRepositoryAdapter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class TutorConfig {

    @Bean
    public TutorRepositoryPort tutorRepositoryPort(JpaTutorRepository jpaTutorRepository) {
        return new TutorRepositoryAdapter(jpaTutorRepository);
    }

    @Bean
    public TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort(
            JpaTutorPeriodoRepository jpaTutorPeriodoRepository,
            JpaTutorPeriodoLogRepository jpaTutorPeriodoLogRepository) {
        return new TutorPeriodoRepositoryAdapter(jpaTutorPeriodoRepository, jpaTutorPeriodoLogRepository);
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
                                     RoleAssignmentService roleAssignmentService,
                                     TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort,
                                     @Autowired(required = false) PeriodoAcademicoService periodoAcademicoService,
                                     @Autowired(required = false) AssignmentRepositoryPort assignmentRepositoryPort,
                                     @Autowired(required = false) StudentRepositoryPort studentRepositoryPort,
                                     @Autowired(required = false) EntrevistaJpaRepository entrevistaJpaRepository) {
        return new TutorService(
                tutorRepositoryPort,
                tutorPasswordEncoderPort,
                usuarioRepositoryPort,
                roleAssignmentService,
                emailMatriculadoRepositoryPort,
                tutorPeriodoRepositoryPort,
                periodoAcademicoService,
                assignmentRepositoryPort,
                studentRepositoryPort,
                entrevistaJpaRepository);
    }
}