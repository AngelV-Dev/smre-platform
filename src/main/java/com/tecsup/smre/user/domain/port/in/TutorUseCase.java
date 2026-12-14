package com.tecsup.smre.user.domain.port.in;

import com.tecsup.smre.user.application.dto.request.EditarTutorRequest;
import com.tecsup.smre.user.application.dto.request.TutorRequest;
import com.tecsup.smre.user.application.dto.response.CambioPeriodoTutorResponse;
import com.tecsup.smre.user.application.dto.response.HabilitarPeriodoAnteriorResponse;
import com.tecsup.smre.user.application.dto.response.TutorResponse;
import com.tecsup.smre.user.domain.model.TutorPeriodoLog;

import java.util.List;

public interface TutorUseCase {
    TutorResponse crear(TutorRequest request);
    List<TutorResponse> listar();
    TutorResponse obtener(Long id);
    TutorResponse actualizar(Long id, EditarTutorRequest request);
    void cambiarEstado(Long id, boolean activo);
    String cambiarRol(Long id, com.tecsup.smre.auth.domain.model.Role rol, String adminEmail);
    void eliminar(Long id);
    CambioPeriodoTutorResponse cambiarHabilitacionPeriodoActivo(Long id, boolean habilitado, boolean confirmar, String adminEmail);
    HabilitarPeriodoAnteriorResponse habilitarDesdePeriodoAnterior(String adminEmail);
    List<TutorPeriodoLog> listarHistorialPeriodos();
    boolean estaHabilitadoEnPeriodo(Long tutorId, String periodo);
}