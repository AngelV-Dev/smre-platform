package com.tecsup.smre.result.infrastructure.config;

import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.result.domain.port.out.ResultadoRepositoryPort;
import com.tecsup.smre.result.domain.service.ResultadoService;
import com.tecsup.smre.result.infrastructure.adapter.out.persistence.ResultadoRepositoryAdapter;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ResultConfig {

    @Bean
    public ResultadoRepositoryPort resultadoRepositoryPort(EntrevistaJpaRepository jpaEntrevistaRepository) {
        return new ResultadoRepositoryAdapter(jpaEntrevistaRepository);
    }

    @Bean
    public ResultadoService resultadoService(ResultadoRepositoryPort resultadoRepositoryPort,
                                             StudentRepositoryPort studentRepositoryPort,
                                             CarreraService carreraService,
                                             JpaAlumnoCarreraHistorialRepository jpaAlumnoCarreraHistorialRepository,
                                             @Autowired(required = false) PeriodoAcademicoService periodoAcademicoService,
                                             @Autowired(required = false) AssignmentRepositoryPort assignmentRepositoryPort,
                                             @Autowired(required = false) JpaTutorRepository jpaTutorRepository,
                                             @Autowired(required = false) TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort) {
        return new ResultadoService(
                resultadoRepositoryPort,
                studentRepositoryPort,
                carreraService,
                jpaAlumnoCarreraHistorialRepository,
                periodoAcademicoService,
                assignmentRepositoryPort,
                jpaTutorRepository,
                tutorPeriodoRepositoryPort
        );
    }
}
