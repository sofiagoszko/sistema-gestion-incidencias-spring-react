package com.api.sgri.service;

import java.util.List;
import java.util.stream.Collectors;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.api.sgri.dto.CategoriaTipoDTO;
import com.api.sgri.dto.TipoRequerimientoDTO;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.CategoriaTipoMapper;
import com.api.sgri.mapper.TipoRequerimientoMapper;
import com.api.sgri.model.CategoriaTipo;

import com.api.sgri.model.TipoRequerimiento;

import com.api.sgri.repository.CategoriaTipoRepository;
import com.api.sgri.repository.TipoRequerimientoRepository;

@Service
public class TipoRequerimientoService {

    @Autowired
    private TipoRequerimientoRepository tipoRequerimientoRepository;
    @Autowired
    private CategoriaTipoRepository categoriaTipoRepository;
    @Autowired
    private TipoRequerimientoMapper tipoRequerimientoMapper;
    @Autowired
    private CategoriaTipoMapper categoriaTipoMapper;

    public TipoRequerimiento crearTipoRequerimiento(TipoRequerimiento tipoRequerimiento){        
        tipoRequerimientoRepository.save(tipoRequerimiento);
        return tipoRequerimiento;
    }

    public List<TipoRequerimientoDTO> getTipoRequerimientos() {
        return tipoRequerimientoRepository.findAll().stream()
                .map(tipoRequerimientoMapper::toDTO)
                .collect(Collectors.toList());
    }

    public TipoRequerimiento getTipoRequerimentoById(Long id) throws NotFoundException {
        TipoRequerimiento tipoRequerimiento = tipoRequerimientoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Tipo de requerimiento no encontrado"));
        return tipoRequerimiento;
    }

    public CategoriaTipo crearCategoriaTipo(Long tipoRequerimientoId, CategoriaTipoDTO categoriaDTO) throws NotFoundException {
        TipoRequerimiento tipoRequerimiento = getTipoRequerimentoById(tipoRequerimientoId);
        return categoriaTipoRepository.save(new CategoriaTipo(categoriaDTO.getDescripcion(), tipoRequerimiento));
    }


    public List<CategoriaTipoDTO> getCategorias(Long tipoRequerimientoId){
        return categoriaTipoRepository.findByTipoRequerimiento_Id(tipoRequerimientoId).stream()
                .map(categoriaTipoMapper::toDTO)
                .toList();
    }


}
