package com.api.sgri.mapper;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.dto.RequerimientoDTO2;
import com.api.sgri.model.Requerimiento;

@Component
public class RequerimientoMapper2 {

    @Autowired
    private ComentarioMapper2 comentarioMapper2;

    @Autowired
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @Autowired
    private TipoRequerimientoMapper tipoRequerimientoMapper;

    @Autowired
    private ArchivoAdjuntoMapper archivoAdjuntoMapper;

    public RequerimientoDTO2 toDTO(Requerimiento requerimiento) {
        RequerimientoDTO2 dto = new RequerimientoDTO2();
        dto.setId(requerimiento.getId());
        dto.setAsunto(requerimiento.getAsunto());
        dto.setCodigo(requerimiento.getCodigo());
        dto.setDescripcion(requerimiento.getDescripcion());
        dto.setEstado(requerimiento.getEstado());
        dto.setFechaHora(requerimiento.getFechaHora());
        dto.setPrioridad(requerimiento.getPrioridad());
        dto.setCategoriaTipo(requerimiento.getCategoria());

        dto.setTipoRequerimiento(tipoRequerimientoMapper.toDTO(requerimiento.getTipoRequerimiento()));
        dto.setUsuarioEmisor(usuarioEmpresaMapper.toResumen(requerimiento.getUsuarioEmisor()));
        dto.setUsuarioDestinatario(requerimiento.getUsuarioDestinatario() != null
                ? usuarioEmpresaMapper.toResumen(requerimiento.getUsuarioDestinatario())
                : null);

        dto.setComentarios(requerimiento.getComentarios() != null
                ? requerimiento.getComentarios().stream().map(comentarioMapper2::toDTO).toList()
                : List.of());

        dto.setArchivosAdjuntos(requerimiento.getArchivosAdjuntos() != null
                ? requerimiento.getArchivosAdjuntos().stream().map(archivoAdjuntoMapper::toDTO).toList()
                : List.of());
        return dto;
    }
}
