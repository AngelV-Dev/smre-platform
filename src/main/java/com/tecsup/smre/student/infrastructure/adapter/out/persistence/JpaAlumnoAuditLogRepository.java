package com.tecsup.smre.student.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JpaAlumnoAuditLogRepository extends JpaRepository<AlumnoAuditLogEntity, Long> {
    List<AlumnoAuditLogEntity> findByAlumnoIdOrderByFechaModificacionDesc(Long alumnoId);
}
