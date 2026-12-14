package com.tecsup.smre.career.application.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActualizarDuracionCarreraRequest {

    @NotNull(message = "La duración en ciclos es obligatoria")
    @Min(value = 1, message = "La duración debe ser al menos 1 ciclo")
    @Max(value = 12, message = "La duración no puede exceder 12 ciclos")
    private Integer duracionCiclos;

    @Min(value = 1, message = "La cantidad mínima de secciones es 1")
    @Max(value = 10, message = "La cantidad máxima de secciones es 10")
    private Integer cantidadSecciones;
}
