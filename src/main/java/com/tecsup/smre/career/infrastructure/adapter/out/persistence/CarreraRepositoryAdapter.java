package com.tecsup.smre.career.infrastructure.adapter.out.persistence;

import com.tecsup.smre.career.domain.model.Carrera;
import com.tecsup.smre.career.domain.port.out.CarreraRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CarreraRepositoryAdapter implements CarreraRepositoryPort {

    private final JpaCarreraRepository jpaCarreraRepository;
    private final CarreraMapper carreraMapper;

    public CarreraRepositoryAdapter(JpaCarreraRepository jpaCarreraRepository, CarreraMapper carreraMapper) {
        this.jpaCarreraRepository = jpaCarreraRepository;
        this.carreraMapper = carreraMapper;
    }

    @Override
    public List<Carrera> findAll() {
        return jpaCarreraRepository.findAll().stream()
                .map(carreraMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Carrera> findById(Long id) {
        return jpaCarreraRepository.findById(id).map(carreraMapper::toDomain);
    }

    @Override
    public Optional<Carrera> findByNombre(String nombre) {
        if (nombre == null) return Optional.empty();
        return jpaCarreraRepository.findByNombreIgnoreCase(nombre.trim()).map(carreraMapper::toDomain);
    }

    @Override
    public Carrera save(Carrera carrera) {
        CarreraEntity entity = carreraMapper.toEntity(carrera);
        CarreraEntity saved = jpaCarreraRepository.save(entity);
        return carreraMapper.toDomain(saved);
    }

    @Override
    public boolean existsByNombre(String nombre) {
        if (nombre == null) return false;
        return jpaCarreraRepository.existsByNombreIgnoreCase(nombre.trim());
    }

    @Override
    public void deleteById(Long id) {
        jpaCarreraRepository.deleteById(id);
    }
}
