package com.tecsup.smre.career.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarreraResponseDto {
    private Long id;
    private String nombre;
    private Integer duracionCiclos;
    private Integer cantidadSecciones;
}
