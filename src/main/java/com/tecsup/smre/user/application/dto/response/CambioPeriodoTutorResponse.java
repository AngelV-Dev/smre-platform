package com.tecsup.smre.user.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CambioPeriodoTutorResponse {
    private boolean confirmacionRequerida;
    private String advertencia;
    private String periodo;
    private boolean habilitado;
    private int asignacionesCount;
    private int entrevistasCount;
    @Builder.Default
    private List<String> alumnosEspeciales = List.of();
}
