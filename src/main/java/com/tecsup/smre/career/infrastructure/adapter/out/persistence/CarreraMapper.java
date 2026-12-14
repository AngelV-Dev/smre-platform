package com.tecsup.smre.career.infrastructure.adapter.out.persistence;

import com.tecsup.smre.career.domain.model.Carrera;
import org.springframework.stereotype.Component;

@Component
public class CarreraMapper {

    public Carrera toDomain(CarreraEntity entity) {
        if (entity == null) return null;
        int secciones = (entity.getCantidadSecciones() != null && entity.getCantidadSecciones() >= 1)
                ? entity.getCantidadSecciones()
                : 4;
        return Carrera.builder()
                .id(entity.getId())
                .nombre(entity.getNombre())
                .duracionCiclos(entity.getDuracionCiclos())
                .cantidadSecciones(secciones)
                .build();
    }

    public CarreraEntity toEntity(Carrera domain) {
        if (domain == null) return null;
        int secciones = (domain.getCantidadSecciones() != null && domain.getCantidadSecciones() >= 1)
                ? domain.getCantidadSecciones()
                : 4;
        return CarreraEntity.builder()
                .id(domain.getId())
                .nombre(domain.getNombre())
                .duracionCiclos(domain.getDuracionCiclos())
                .cantidadSecciones(secciones)
                .build();
    }
}
