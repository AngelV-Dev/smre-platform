package com.tecsup.smre.user.domain.port.out;

import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.model.TutorPeriodoLog;

import java.util.List;
import java.util.Optional;

public interface TutorPeriodoRepositoryPort {
    Optional<TutorPeriodo> findByTutorIdAndPeriodo(Long tutorId, String periodo);
    List<TutorPeriodo> findByTutorId(Long tutorId);
    List<TutorPeriodo> findByPeriodoAndHabilitadoTrue(String periodo);
    List<TutorPeriodo> findAll();
    TutorPeriodo save(TutorPeriodo tutorPeriodo);
    TutorPeriodoLog saveLog(TutorPeriodoLog log);
    List<TutorPeriodoLog> findAllLogsOrderByFechaDesc();
}
