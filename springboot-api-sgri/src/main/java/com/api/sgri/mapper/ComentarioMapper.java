package com.api.sgri.mapper;

import org.springframework.stereotype.Component;

import com.api.sgri.dto.ComentarioCrearRequest;
import com.api.sgri.model.Comentario;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.UsuarioEmpresa;

@Component
public class ComentarioMapper {

    public Comentario fromRequest(ComentarioCrearRequest request, UsuarioEmpresa usuarioEmisor, Requerimiento requerimiento) {
        Comentario comentario = new Comentario();
        comentario.setAsunto(request.getAsunto());
        comentario.setDescripcion(request.getDescripcion());
        comentario.setUsuarioEmisorComentario(usuarioEmisor);
        comentario.setRequerimiento(requerimiento);
        return comentario;
    }
}
