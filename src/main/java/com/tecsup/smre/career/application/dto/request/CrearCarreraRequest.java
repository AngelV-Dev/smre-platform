package com.tecsup.smre.career.application.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearCarreraRequest {

    @NotBlank(message = "El nombre de la carrera no puede estar vacío")
    private String nombre;

    @NotNull(message = "La duración en ciclos es obligatoria")
    @Min(value = 1, message = "La duración mínima es 1 ciclo")
    @Max(value = 12, message = "La duración máxima es 12 ciclos")
    private Integer duracionCiclos;
}
