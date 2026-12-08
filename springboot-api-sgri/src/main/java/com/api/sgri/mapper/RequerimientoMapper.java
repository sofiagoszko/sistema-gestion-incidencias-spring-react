package com.api.sgri.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoDTO;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.model.UsuarioEmpresa;

@Component
public class RequerimientoMapper {


    @Autowired
    private ComentarioMapper2 comentarioMapper2;

    @Autowired
    private ArchivoAdjuntoMapper archivoAdjuntoMapper;

    public RequerimientoMapper() {
    }
    public RequerimientoDTO toDTO(Requerimiento requerimiento) {
        RequerimientoDTO dto = new RequerimientoDTO();

        dto.setId(requerimiento.getId());
        dto.setAsunto(requerimiento.getAsunto());
        dto.setCodigo(requerimiento.getCodigo());
        dto.setDescripcion(requerimiento.getDescripcion());
        dto.setEstado(requerimiento.getEstado());
        dto.setFechaHora(requerimiento.getFechaHora());
        dto.setPrioridad(requerimiento.getPrioridad());
        dto.setCategoriaTipo(requerimiento.getCategoria());

        dto.setTipoRequerimiento(requerimiento.getTipoRequerimiento().getId());
        dto.setUsuarioEmisor(requerimiento.getUsuarioEmisor().getId());
        dto.setUsuarioDestinatario(requerimiento.getUsuarioDestinatario() != null ? requerimiento.getUsuarioDestinatario().getId() : null);

        if (requerimiento.getComentarios() != null) {
            dto.setComentarios(requerimiento.getComentarios().stream()
                .map(comentarioMapper2::toDTO)
                .collect(Collectors.toList()));
        }else {
            requerimiento.setComentarios(new ArrayList<>());
        }

        dto.setArchivosAdjuntos(requerimiento.getArchivosAdjuntos() != null
                ? requerimiento.getArchivosAdjuntos().stream().map(archivoAdjuntoMapper::toDTO).toList()
                : List.of());

        return dto;
    }

    public Requerimiento fromRequest(RequerimientoCrearRequest request, TipoRequerimiento tipoRequerimiento,
                                     UsuarioEmpresa usuarioEmisor, UsuarioEmpresa usuarioDestinatario) {
        Requerimiento requerimiento = new Requerimiento();
        requerimiento.setAsunto(request.getAsunto());
        requerimiento.setDescripcion(request.getDescripcion());
        requerimiento.setPrioridad(request.getPrioridad());
        requerimiento.setCategoria(request.getCategoriaTipo());
        requerimiento.setTipoRequerimiento(tipoRequerimiento);
        requerimiento.setUsuarioEmisor(usuarioEmisor);
        requerimiento.setUsuarioDestinatario(usuarioDestinatario);
        requerimiento.setComentarios(new ArrayList<>());
        return requerimiento;
    }
}
