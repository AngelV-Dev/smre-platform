package com.tecsup.smre.student.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JpaAlumnoCarreraHistorialRepository extends JpaRepository<AlumnoCarreraHistorialEntity, Long> {
    List<AlumnoCarreraHistorialEntity> findByAlumnoIdOrderByFechaRegistroAsc(Long alumnoId);
}
