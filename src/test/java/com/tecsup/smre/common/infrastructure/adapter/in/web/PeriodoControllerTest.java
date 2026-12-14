package com.tecsup.smre.common.infrastructure.adapter.in.web;

import com.tecsup.smre.common.dto.PeriodoActivoRequest;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class PeriodoControllerTest {

    @Test
    @DisplayName("GET /periodo-activo devuelve periodo activo actual")
    void getPeriodoActivoDevuelvePeriodo() {
        PeriodoAcademicoService service = mock(PeriodoAcademicoService.class);
        when(service.getPeriodoActivo()).thenReturn("2026-II");

        PeriodoController controller = new PeriodoController(service);
        var response = controller.getPeriodoActivo();

        assertNotNull(response.getBody());
        assertEquals("2026-II", response.getBody().getData().getPeriodo());
    }

    @Test
    @DisplayName("PUT /periodo-activo actualiza y devuelve el nuevo periodo activo")
    void setPeriodoActivoActualizaPeriodo() {
        PeriodoAcademicoService service = mock(PeriodoAcademicoService.class);
        when(service.setPeriodoActivo(eq("2027-1"), any())).thenReturn("2027-I");

        PeriodoController controller = new PeriodoController(service);
        var response = controller.setPeriodoActivo(new PeriodoActivoRequest("2027-1"), null);

        assertNotNull(response.getBody());
        assertEquals("2027-I", response.getBody().getData().getPeriodo());
    }
}
