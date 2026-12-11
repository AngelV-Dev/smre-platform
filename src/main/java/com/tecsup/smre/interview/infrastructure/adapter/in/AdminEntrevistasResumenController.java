package com.tecsup.smre.interview.infrastructure.adapter.in;

import com.tecsup.smre.common.dto.ApiResponse;
import com.tecsup.smre.interview.application.dto.response.ResumenEntrevistasResponseDto;
import com.tecsup.smre.interview.application.port.in.GetResumenEntrevistasAdminUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/entrevistas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEntrevistasResumenController {

    private final GetResumenEntrevistasAdminUseCase useCase;

    public AdminEntrevistasResumenController(GetResumenEntrevistasAdminUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/resumen")
    public ResponseEntity<ApiResponse<ResumenEntrevistasResponseDto>> getResumen(
            @RequestParam(required = false) String agruparPor,
            @RequestParam(required = false) String periodo) {
        ResumenEntrevistasResponseDto resultado = useCase.execute(agruparPor, periodo);
        return ResponseEntity.ok(ApiResponse.success(resultado, "Resumen obtenido exitosamente"));
    }
}
