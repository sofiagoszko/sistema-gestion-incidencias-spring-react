package com.api.sgri.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.api.sgri.dto.CategoriaTipoDTO;
import com.api.sgri.mapper.CategoriaTipoMapper;
import com.api.sgri.repository.CategoriaTipoRepository;

@Service
public class CategoriaTipoService {

    @Autowired
    private CategoriaTipoRepository categoriaTipoRepository;

    @Autowired
    private CategoriaTipoMapper categoriaTipoMapper;

    public List<CategoriaTipoDTO> obtenerCategorias() {
        return categoriaTipoRepository.findAll().stream()
                .map(categoriaTipoMapper::toDTO)
                .toList();
    }

    public List<CategoriaTipoDTO> obtenerCategoriasPorTipo(Long tipoId) {
        return categoriaTipoRepository.findByTipoRequerimiento_Id(tipoId).stream()
                .map(categoriaTipoMapper::toDTO)
                .toList();
    }
}
