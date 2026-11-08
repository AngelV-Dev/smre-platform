package com.tecsup.smre.csv.domain.port.in;

import com.tecsup.smre.csv.application.dto.response.CsvUploadResponseDto;
import org.springframework.web.multipart.MultipartFile;

public interface CargaCsvUseCase {
    default CsvUploadResponseDto cargar(MultipartFile file) {
        return cargar(file, true);
    }
    CsvUploadResponseDto cargar(MultipartFile file, boolean permitirNuevos);
}

