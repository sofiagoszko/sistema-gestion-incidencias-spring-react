package com.api.sgri.mapper;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoDTO;
import com.api.sgri.dto.RequerimientoListadoDTO;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.model.UsuarioEmpresa;

@Component
public class RequerimientoMapper {

    @Autowired
    private ComentarioMapper comentarioMapper;

    @Autowired
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @Autowired
    private TipoRequerimientoMapper tipoRequerimientoMapper;

    @Autowired
    private ArchivoAdjuntoMapper archivoAdjuntoMapper;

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

        dto.setTipoRequerimiento(tipoRequerimientoMapper.toDTO(requerimiento.getTipoRequerimiento()));
        dto.setUsuarioEmisor(usuarioEmpresaMapper.toResumen(requerimiento.getUsuarioEmisor()));
        dto.setUsuarioDestinatario(requerimiento.getUsuarioDestinatario() != null
                ? usuarioEmpresaMapper.toResumen(requerimiento.getUsuarioDestinatario())
                : null);

        dto.setComentarios(requerimiento.getComentarios() != null
                ? requerimiento.getComentarios().stream().map(comentarioMapper::toDTO).toList()
                : List.of());
        dto.setArchivosAdjuntos(requerimiento.getArchivosAdjuntos() != null
                ? requerimiento.getArchivosAdjuntos().stream().map(archivoAdjuntoMapper::toDTO).toList()
                : List.of());
        return dto;
    }

    public RequerimientoListadoDTO toListado(Requerimiento requerimiento) {
        return new RequerimientoListadoDTO(
                requerimiento.getId(),
                requerimiento.getCodigo(),
                requerimiento.getEstado(),
                requerimiento.getPrioridad(),
                requerimiento.getTipoRequerimiento().getCodigo(),
                requerimiento.getCategoria(),
                requerimiento.getAsunto(),
                requerimiento.getFechaHora(),
                usuarioEmpresaMapper.toResumen(requerimiento.getUsuarioEmisor()),
                requerimiento.getUsuarioDestinatario() != null
                        ? usuarioEmpresaMapper.toResumen(requerimiento.getUsuarioDestinatario())
                        : null);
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
