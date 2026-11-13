package com.tecsup.smre.career.domain.service;

import com.tecsup.smre.career.application.dto.request.ActualizarDuracionCarreraRequest;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.model.Carrera;
import com.tecsup.smre.career.domain.port.in.ManageCarreraUseCase;
import com.tecsup.smre.career.domain.port.out.CarreraRepositoryPort;
import com.tecsup.smre.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CarreraService implements ManageCarreraUseCase {

    public static final int DURACION_DEFAULT = 6;

    private final CarreraRepositoryPort carreraRepositoryPort;

    public CarreraService(CarreraRepositoryPort carreraRepositoryPort) {
        this.carreraRepositoryPort = carreraRepositoryPort;
    }

    @Override
    public List<CarreraResponseDto> listarCarreras() {
        return carreraRepositoryPort.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public CarreraResponseDto obtenerPorNombre(String nombre) {
        Carrera carrera = carreraRepositoryPort.findByNombre(nombre)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la carrera: " + nombre));
        return toResponse(carrera);
    }

    @Override
    public CarreraResponseDto actualizarDuracion(Long id, ActualizarDuracionCarreraRequest request) {
        Carrera carrera = carreraRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la carrera con id: " + id));

        carrera.setDuracionCiclos(request.getDuracionCiclos());
        Carrera updated = carreraRepositoryPort.save(carrera);
        return toResponse(updated);
    }

    @Override
    public int obtenerDuracionPorCarrera(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return DURACION_DEFAULT;
        }
        return carreraRepositoryPort.findByNombre(nombre)
                .map(Carrera::getDuracionCiclos)
                .filter(d -> d != null && d > 0)
                .orElse(DURACION_DEFAULT);
    }

    public Carrera asegurarCarrera(String nombre, int duracionCiclosDefault) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        String cleanNombre = nombre.trim();
        return carreraRepositoryPort.findByNombre(cleanNombre)
                .orElseGet(() -> carreraRepositoryPort.save(Carrera.builder()
                        .nombre(cleanNombre)
                        .duracionCiclos(duracionCiclosDefault > 0 ? duracionCiclosDefault : DURACION_DEFAULT)
                        .build()));
    }

    private CarreraResponseDto toResponse(Carrera carrera) {
        return CarreraResponseDto.builder()
                .id(carrera.getId())
                .nombre(carrera.getNombre())
                .duracionCiclos(carrera.getDuracionCiclos())
                .build();
    }
}
