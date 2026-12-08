package com.api.sgri.mapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDTO;
import com.api.sgri.model.ArchivoComentario;

@Component
public class ArchivoComentarioMapper {

    @Autowired
    private AppProperties appProperties;

    public ArchivoDTO toDTO(ArchivoComentario archivoComentario) {
        String url = String.format("%s/api/requerimiento/comentarios/%d/archivos/%d/descarga",
                appProperties.baseUrl(), archivoComentario.getComentario().getId(), archivoComentario.getId());
        return new ArchivoDTO(archivoComentario.getId(), archivoComentario.getNombre(), url);
    }
}
