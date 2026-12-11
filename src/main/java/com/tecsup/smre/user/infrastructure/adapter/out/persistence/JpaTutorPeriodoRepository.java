package com.tecsup.smre.user.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JpaTutorPeriodoRepository extends JpaRepository<TutorPeriodoEntity, Long> {
    Optional<TutorPeriodoEntity> findByTutorIdAndPeriodo(Long tutorId, String periodo);
    List<TutorPeriodoEntity> findByTutorId(Long tutorId);
    List<TutorPeriodoEntity> findByPeriodoAndHabilitadoTrue(String periodo);
}
