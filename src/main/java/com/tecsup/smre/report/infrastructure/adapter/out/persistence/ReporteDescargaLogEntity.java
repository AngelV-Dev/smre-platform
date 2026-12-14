package com.tecsup.smre.report.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "reporte_descarga_log")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteDescargaLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_email", nullable = false, length = 150)
    private String usuarioEmail;

    @Column(name = "usuario_nombre", length = 200)
    private String usuarioNombre;

    @Column(name = "periodo", nullable = false, length = 20)
    private String periodo;

    @Column(name = "incluir_detalle", nullable = false)
    private boolean incluirDetalle;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;
}
