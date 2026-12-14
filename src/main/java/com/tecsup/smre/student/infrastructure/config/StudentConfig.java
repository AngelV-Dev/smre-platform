package com.tecsup.smre.student.infrastructure.config;

import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.assignment.infrastructure.persistence.repository.AsignacionJpaRepository;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.domain.service.StudentService;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoAuditLogRepository;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoRepository;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.StudentRepositoryAdapter;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class StudentConfig {

    @Bean
    public StudentRepositoryPort studentRepositoryPort(JpaAlumnoRepository jpaAlumnoRepository) {
        return new StudentRepositoryAdapter(jpaAlumnoRepository);
    }

    @Bean
    public StudentService studentService(StudentRepositoryPort studentRepositoryPort,
                                         JpaAlumnoCarreraHistorialRepository jpaAlumnoCarreraHistorialRepository,
                                         JpaAlumnoAuditLogRepository jpaAlumnoAuditLogRepository,
                                         @Lazy EntrevistaJpaRepository entrevistaJpaRepository,
                                         @Lazy AsignacionJpaRepository asignacionJpaRepository,
                                         @Lazy JpaTutorRepository jpaTutorRepository,
                                         @Lazy PeriodoAcademicoService periodoAcademicoService,
                                         @Lazy AssignmentRepositoryPort assignmentRepositoryPort,
                                         @Lazy UsuarioRepositoryPort usuarioRepositoryPort,
                                         @Lazy TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort) {
        return new StudentService(
                studentRepositoryPort,
                jpaAlumnoCarreraHistorialRepository,
                jpaAlumnoAuditLogRepository,
                entrevistaJpaRepository,
                asignacionJpaRepository,
                jpaTutorRepository,
                periodoAcademicoService,
                assignmentRepositoryPort,
                usuarioRepositoryPort,
                tutorPeriodoRepositoryPort
        );
    }
}