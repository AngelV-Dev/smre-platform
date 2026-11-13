package com.tecsup.smre.csv.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CsvPreviewResponseDto {
    private int totalFilas;
    private int nuevos;
    private int actualizados;
    private int suspendidos;
    private int errores;
    private List<CsvErrorDto> detalleErrores;
    private List<CsvNoCoincidenteDto> noCoincidentes;
}
