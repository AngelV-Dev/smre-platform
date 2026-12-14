package com.tecsup.smre.assignment.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SincronizarAsignacionesResponse {
    private boolean confirmacionRequerida;
    private String advertencia;
    private List<AssignmentResponse> asignaciones;
}
