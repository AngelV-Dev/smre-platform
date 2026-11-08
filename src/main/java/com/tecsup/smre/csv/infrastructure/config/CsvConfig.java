package com.tecsup.smre.csv.infrastructure.config;

import com.tecsup.smre.csv.domain.service.CsvService;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CsvConfig {

    @Bean
    public CsvService csvService(StudentRepositoryPort studentRepositoryPort,
                                 JpaAlumnoCarreraHistorialRepository jpaAlumnoCarreraHistorialRepository) {
        return new CsvService(studentRepositoryPort, jpaAlumnoCarreraHistorialRepository);
    }
}
