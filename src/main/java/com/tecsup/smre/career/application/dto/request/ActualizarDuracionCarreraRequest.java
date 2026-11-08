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
}
