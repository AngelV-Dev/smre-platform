package com.tecsup.smre.career.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "carreras")
public class CarreraEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String nombre;

    @Column(name = "duracion_ciclos", nullable = false)
    private Integer duracionCiclos;

    @Column(name = "cantidad_secciones", nullable = false)
    @Builder.Default
    private Integer cantidadSecciones = 4;
}
