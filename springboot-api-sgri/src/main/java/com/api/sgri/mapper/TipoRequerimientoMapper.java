package com.api.sgri.mapper;

import java.util.ArrayList;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.api.sgri.dto.CategoriaTipoDTO;
import com.api.sgri.dto.TipoRequerimientoDTO;
import com.api.sgri.model.CategoriaTipo;
import com.api.sgri.model.TipoRequerimiento;

@Component
public class TipoRequerimientoMapper {
    @Autowired
    private CategoriaTipoMapper categoriaTipoMapper;

    public TipoRequerimientoMapper(){

    }

    public TipoRequerimientoDTO toDTO(TipoRequerimiento tipoRequerimiento){
        TipoRequerimientoDTO dto = new TipoRequerimientoDTO();

        dto.setId(tipoRequerimiento.getId());
        dto.setCodigo(tipoRequerimiento.getCodigo());
        dto.setDescripcion(tipoRequerimiento.getDescripcion());

        if (tipoRequerimiento.getCategorias() != null) {
            for (CategoriaTipo categoriaTipo : tipoRequerimiento.getCategorias()) {
                dto.nuevaCategoria(categoriaTipoMapper.toDTO(categoriaTipo));
            }
        }
        return dto;
    }

    public TipoRequerimiento fromDTO(TipoRequerimientoDTO dto){
        TipoRequerimiento tipoRequerimiento = new TipoRequerimiento();

        tipoRequerimiento.setCodigo(dto.getCodigo());
        tipoRequerimiento.setDescripcion(dto.getDescripcion());
        tipoRequerimiento.setRequerimientos(new ArrayList<>());
        tipoRequerimiento.setCategorias(new ArrayList<>());

        if (dto.getCategorias() != null) {
            for (CategoriaTipoDTO categoriaTipoDTO : dto.getCategorias()) {
                CategoriaTipo categoria = new CategoriaTipo();
                categoria.setDescripcion(categoriaTipoDTO.getDescripcion());
                categoria.setTipoRequerimiento(tipoRequerimiento);
                tipoRequerimiento.nuevaCategoria(categoria);
            }
        }
        return tipoRequerimiento;
    }
}
