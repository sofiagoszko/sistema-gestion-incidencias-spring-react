package com.api.sgri.controller;

import java.util.List;

import com.api.sgri.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.api.sgri.dto.CategoriaTipoDTO;
import com.api.sgri.dto.TipoRequerimientoDTO;
import com.api.sgri.mapper.CategoriaTipoMapper;
import com.api.sgri.mapper.TipoRequerimientoMapper;
import com.api.sgri.model.CategoriaTipo;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.response.ResponseFactory;
import com.api.sgri.service.TipoRequerimientoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/tipo-requerimiento")
public class TipoRequerimientoController {

    @Autowired
    private TipoRequerimientoService tipoRequerimientoService;
    @Autowired
    private ResponseFactory responseFactory;
    @Autowired
    private TipoRequerimientoMapper tipoRequerimientoMapper;
    @Autowired
    private CategoriaTipoMapper categoriaTipoMapper;

    @GetMapping("/{id}/categorias")
    public ResponseEntity<List<CategoriaTipoDTO>> getCategoriasPorTipo(@PathVariable Long id) {
        return ResponseEntity.ok(tipoRequerimientoService.getCategorias(id));
    }

    @GetMapping("/tipos")
    public ResponseEntity<Object> getAll(@RequestParam(required = false) String param) {
        List<TipoRequerimientoDTO> tiposRequerimiento = tipoRequerimientoService.getTipoRequerimientos();
        return ResponseEntity.ok(tiposRequerimiento);
    }

    @GetMapping("/tipos/{id}")
    public ResponseEntity<Object> getTipoDeRequerimiento(@PathVariable Long id) throws NotFoundException {
        TipoRequerimiento tipoRequerimiento = tipoRequerimientoService.getTipoRequerimentoById(id);
        return responseFactory.ok("Tipo de requerimiento obtenido con éxito", tipoRequerimientoMapper.toDTO(tipoRequerimiento));
    }

    @PostMapping()
    public ResponseEntity<Object> createTipoRequerimiento(@Valid @RequestBody TipoRequerimientoDTO dto) {
        TipoRequerimiento tipoRequerimiento = tipoRequerimientoService.crearTipoRequerimiento(tipoRequerimientoMapper.fromDTO(dto));
        return responseFactory.created("Se ha creado un nuevo tipo de requerimiento", tipoRequerimientoMapper.toDTO(tipoRequerimiento));
    }

    @PostMapping("/{id}/categoria")
    public ResponseEntity<Object> createCategoria(@PathVariable Long id, @Valid @RequestBody CategoriaTipoDTO categoriaDTO)
            throws NotFoundException {
        TipoRequerimiento tipoRequerimiento = tipoRequerimientoService.getTipoRequerimentoById(id);

        CategoriaTipo categoria = new CategoriaTipo();
        categoria.setDescripcion(categoriaDTO.getDescripcion());
        categoria.setTipoRequerimiento(tipoRequerimiento);

        CategoriaTipo categoriaCreada = tipoRequerimientoService.crearCategoriaTipo(categoria);
        return responseFactory.created("Se ha agregado una nueva categoría", categoriaTipoMapper.toDTO(categoriaCreada));
    }

}
