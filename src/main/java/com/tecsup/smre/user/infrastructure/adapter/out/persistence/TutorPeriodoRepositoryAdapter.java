package com.tecsup.smre.user.infrastructure.adapter.out.persistence;

import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.model.TutorPeriodoLog;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;

import java.util.List;
import java.util.Optional;

public class TutorPeriodoRepositoryAdapter implements TutorPeriodoRepositoryPort {

    private final JpaTutorPeriodoRepository jpaTutorPeriodoRepository;
    private final JpaTutorPeriodoLogRepository jpaTutorPeriodoLogRepository;

    public TutorPeriodoRepositoryAdapter(JpaTutorPeriodoRepository jpaTutorPeriodoRepository,
                                         JpaTutorPeriodoLogRepository jpaTutorPeriodoLogRepository) {
        this.jpaTutorPeriodoRepository = jpaTutorPeriodoRepository;
        this.jpaTutorPeriodoLogRepository = jpaTutorPeriodoLogRepository;
    }

    @Override
    public Optional<TutorPeriodo> findByTutorIdAndPeriodo(Long tutorId, String periodo) {
        return jpaTutorPeriodoRepository.findByTutorIdAndPeriodo(tutorId, periodo)
                .map(this::toDomain);
    }

    @Override
    public List<TutorPeriodo> findByTutorId(Long tutorId) {
        return jpaTutorPeriodoRepository.findByTutorId(tutorId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<TutorPeriodo> findByPeriodoAndHabilitadoTrue(String periodo) {
        return jpaTutorPeriodoRepository.findByPeriodoAndHabilitadoTrue(periodo).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<TutorPeriodo> findAll() {
        return jpaTutorPeriodoRepository.findAll().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public TutorPeriodo save(TutorPeriodo tutorPeriodo) {
        TutorPeriodoEntity entity = TutorPeriodoEntity.builder()
                .id(tutorPeriodo.getId())
                .tutorId(tutorPeriodo.getTutorId())
                .periodo(tutorPeriodo.getPeriodo())
                .habilitado(tutorPeriodo.isHabilitado())
                .build();
        return toDomain(jpaTutorPeriodoRepository.save(entity));
    }

    @Override
    public TutorPeriodoLog saveLog(TutorPeriodoLog log) {
        TutorPeriodoLogEntity entity = TutorPeriodoLogEntity.builder()
                .id(log.getId())
                .tutorId(log.getTutorId())
                .tutorEmail(log.getTutorEmail())
                .tutorNombre(log.getTutorNombre())
                .periodo(log.getPeriodo())
                .accion(log.getAccion())
                .realizadoPor(log.getRealizadoPor())
                .fecha(log.getFecha())
                .detalle(log.getDetalle())
                .build();
        TutorPeriodoLogEntity saved = jpaTutorPeriodoLogRepository.save(entity);
        return toDomainLog(saved);
    }

    @Override
    public List<TutorPeriodoLog> findAllLogsOrderByFechaDesc() {
        return jpaTutorPeriodoLogRepository.findAllByOrderByFechaDesc().stream()
                .map(this::toDomainLog)
                .toList();
    }

    private TutorPeriodo toDomain(TutorPeriodoEntity entity) {
        return TutorPeriodo.builder()
                .id(entity.getId())
                .tutorId(entity.getTutorId())
                .periodo(entity.getPeriodo())
                .habilitado(entity.isHabilitado())
                .build();
    }

    private TutorPeriodoLog toDomainLog(TutorPeriodoLogEntity entity) {
        return TutorPeriodoLog.builder()
                .id(entity.getId())
                .tutorId(entity.getTutorId())
                .tutorEmail(entity.getTutorEmail())
                .tutorNombre(entity.getTutorNombre())
                .periodo(entity.getPeriodo())
                .accion(entity.getAccion())
                .realizadoPor(entity.getRealizadoPor())
                .fecha(entity.getFecha())
                .detalle(entity.getDetalle())
                .build();
    }
}
