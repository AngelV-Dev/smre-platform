package com.tecsup.smre.user.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HabilitarPeriodoAnteriorResponse {
    private String periodoAnterior;
    private String periodoActivo;
    private int habilitadosCount;
    private int yaHabilitadosCount;
}
