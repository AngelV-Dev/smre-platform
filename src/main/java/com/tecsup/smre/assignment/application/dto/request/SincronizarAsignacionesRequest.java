package com.tecsup.smre.assignment.application.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SincronizarAsignacionesRequest {

    @Valid
    @Builder.Default
    private List<ItemAsignacion> items = new ArrayList<>();

    private boolean confirmarConEntrevistas;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemAsignacion {
        @NotBlank(message = "La especialidad es obligatoria")
        private String especialidad;

        @NotBlank(message = "El ciclo es obligatorio")
        private String ciclo;

        @NotBlank(message = "La sección/grupo es obligatoria")
        private String grupo;
    }
}
