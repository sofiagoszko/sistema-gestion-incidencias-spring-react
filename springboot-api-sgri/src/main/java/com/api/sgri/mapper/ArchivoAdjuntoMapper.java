package com.api.sgri.mapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDTO;
import com.api.sgri.model.ArchivoAdjunto;

@Component
public class ArchivoAdjuntoMapper {

    private static final String RUTA_DESCARGA = "%s/api/requerimiento/requerimientos/%d/archivos/%d/descarga";

    @Autowired
    private AppProperties appProperties;

    public ArchivoDTO toDTO(ArchivoAdjunto archivoAdjunto) {
        String url = String.format(RUTA_DESCARGA,
                appProperties.baseUrl(), archivoAdjunto.getRequerimiento().getId(), archivoAdjunto.getId());
        return new ArchivoDTO(archivoAdjunto.getId(), archivoAdjunto.getNombre(), url);
    }
}
