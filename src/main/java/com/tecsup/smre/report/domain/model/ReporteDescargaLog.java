package com.tecsup.smre.report.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteDescargaLog {
    private Long id;
    private String usuarioEmail;
    private String usuarioNombre;
    private String periodo;
    private boolean incluirDetalle;
    private LocalDateTime fecha;
}
