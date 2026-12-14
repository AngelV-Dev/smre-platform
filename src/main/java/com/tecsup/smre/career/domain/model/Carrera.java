package com.tecsup.smre.career.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Carrera {
    private Long id;
    private String nombre;
    private Integer duracionCiclos; // 4 o 6 ciclos normalmente
    @Builder.Default
    private Integer cantidadSecciones = 4; // 1..10 (A, B, C...)
}
