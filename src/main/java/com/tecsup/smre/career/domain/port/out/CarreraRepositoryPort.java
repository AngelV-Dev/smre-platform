package com.tecsup.smre.career.domain.port.out;

import com.tecsup.smre.career.domain.model.Carrera;

import java.util.List;
import java.util.Optional;

public interface CarreraRepositoryPort {
    List<Carrera> findAll();
    Optional<Carrera> findById(Long id);
    Optional<Carrera> findByNombre(String nombre);
    Carrera save(Carrera carrera);
    boolean existsByNombre(String nombre);
    void deleteById(Long id);
}
