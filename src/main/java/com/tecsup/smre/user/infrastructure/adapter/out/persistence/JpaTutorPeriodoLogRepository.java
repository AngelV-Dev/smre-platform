package com.tecsup.smre.user.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JpaTutorPeriodoLogRepository extends JpaRepository<TutorPeriodoLogEntity, Long> {
    List<TutorPeriodoLogEntity> findAllByOrderByFechaDesc();
}
