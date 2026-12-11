package com.tecsup.smre.assignment.domain.port.in;

import com.tecsup.smre.assignment.application.dto.request.SincronizarAsignacionesRequest;
import com.tecsup.smre.assignment.application.dto.response.SincronizarAsignacionesResponse;

public interface SincronizarAsignacionesTutorUseCase {
    SincronizarAsignacionesResponse sincronizarTutor(Long tutorId, SincronizarAsignacionesRequest request);
}
