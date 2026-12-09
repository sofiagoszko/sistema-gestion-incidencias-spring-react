package com.api.sgri.mapper;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.dto.ComentarioCrearRequest;
import com.api.sgri.dto.ComentarioDTO;
import com.api.sgri.model.Comentario;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.UsuarioEmpresa;

@Component
public class ComentarioMapper {

    @Autowired
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @Autowired
    private ArchivoComentarioMapper archivoComentarioMapper;

    public ComentarioDTO toDTO(Comentario comentario) {
        ComentarioDTO dto = new ComentarioDTO();
        dto.setId(comentario.getId());
        dto.setAsunto(comentario.getAsunto());
        dto.setDescripcion(comentario.getDescripcion());
        dto.setFecha_hora(comentario.getFecha_hora());
        dto.setUsuarioEmisorComentario(usuarioEmpresaMapper.toResumen(comentario.getUsuarioEmisorComentario()));
        dto.setRequerimiento(comentario.getRequerimiento().getId());
        dto.setArchivosComentario(comentario.getArchivosComentario() != null
                ? comentario.getArchivosComentario().stream().map(archivoComentarioMapper::toDTO).toList()
                : List.of());
        return dto;
    }

    public Comentario fromRequest(ComentarioCrearRequest request, UsuarioEmpresa usuarioEmisor, Requerimiento requerimiento) {
        Comentario comentario = new Comentario();
        comentario.setAsunto(request.getAsunto());
        comentario.setDescripcion(request.getDescripcion());
        comentario.setUsuarioEmisorComentario(usuarioEmisor);
        comentario.setRequerimiento(requerimiento);
        return comentario;
    }
}
