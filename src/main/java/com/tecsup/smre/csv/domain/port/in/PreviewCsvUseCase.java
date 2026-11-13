package com.tecsup.smre.csv.domain.port.in;

import com.tecsup.smre.csv.application.dto.response.CsvPreviewResponseDto;
import org.springframework.web.multipart.MultipartFile;

public interface PreviewCsvUseCase {
    CsvPreviewResponseDto preview(MultipartFile file);
}
