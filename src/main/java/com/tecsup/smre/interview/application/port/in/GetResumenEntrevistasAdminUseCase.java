package com.tecsup.smre.interview.application.port.in;

import com.tecsup.smre.interview.application.dto.response.ResumenEntrevistasResponseDto;

public interface GetResumenEntrevistasAdminUseCase {
    ResumenEntrevistasResponseDto execute(String agruparPor);
    ResumenEntrevistasResponseDto execute(String agruparPor, String periodo);
}
