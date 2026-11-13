package com.tecsup.smre.career.domain.port.in;

import com.tecsup.smre.career.application.dto.request.ActualizarDuracionCarreraRequest;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;

import java.util.List;

public interface ManageCarreraUseCase {
    List<CarreraResponseDto> listarCarreras();
    CarreraResponseDto obtenerPorNombre(String nombre);
    CarreraResponseDto actualizarDuracion(Long id, ActualizarDuracionCarreraRequest request);
    int obtenerDuracionPorCarrera(String nombre);
}
