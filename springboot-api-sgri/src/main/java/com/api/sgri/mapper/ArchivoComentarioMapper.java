package com.api.sgri.mapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDTO;
import com.api.sgri.model.ArchivoComentario;

@Component
public class ArchivoComentarioMapper {

    private static final String RUTA_DESCARGA = "%s/api/requerimiento/comentarios/%d/archivos/%d/descarga";

    @Autowired
    private AppProperties appProperties;

    public ArchivoDTO toDTO(ArchivoComentario archivoComentario) {
        String url = String.format(RUTA_DESCARGA,
                appProperties.baseUrl(), archivoComentario.getComentario().getId(), archivoComentario.getId());
        return new ArchivoDTO(archivoComentario.getId(), archivoComentario.getNombre(), url);
    }
}
