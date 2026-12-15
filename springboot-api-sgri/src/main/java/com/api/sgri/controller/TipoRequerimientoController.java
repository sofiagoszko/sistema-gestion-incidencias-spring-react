package com.api.sgri.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.api.sgri.dto.CategoriaTipoDTO;
import com.api.sgri.dto.TipoRequerimientoDTO;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.CategoriaTipoMapper;
import com.api.sgri.mapper.TipoRequerimientoMapper;
import com.api.sgri.model.CategoriaTipo;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.response.ResponseFactory;
import com.api.sgri.service.TipoRequerimientoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Tipos y categorías")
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
    @Operation(summary = "Lista las categorías de un tipo")
    public ResponseEntity<List<CategoriaTipoDTO>> getCategoriasPorTipo(@PathVariable Long id) {
        return ResponseEntity.ok(tipoRequerimientoService.getCategorias(id));
    }

    @GetMapping("/tipos")
    @Operation(summary = "Lista los tipos de requerimiento")
    public ResponseEntity<Object> getAll() {
        List<TipoRequerimientoDTO> tiposRequerimiento = tipoRequerimientoService.getTipoRequerimientos();
        return ResponseEntity.ok(tiposRequerimiento);
    }

    @GetMapping("/tipos/{id}")
    @Operation(summary = "Obtiene un tipo de requerimiento")
    public ResponseEntity<Object> getTipoDeRequerimiento(@PathVariable Long id) throws NotFoundException {
        TipoRequerimiento tipoRequerimiento = tipoRequerimientoService.getTipoRequerimentoById(id);
        return responseFactory.ok("Tipo de requerimiento obtenido con éxito", tipoRequerimientoMapper.toDTO(tipoRequerimiento));
    }

    @PostMapping()
    @Operation(summary = "Crea un tipo de requerimiento (rol ADMIN)")
    public ResponseEntity<Object> createTipoRequerimiento(@Valid @RequestBody TipoRequerimientoDTO dto) {
        TipoRequerimiento tipoRequerimiento = tipoRequerimientoService.crearTipoRequerimiento(tipoRequerimientoMapper.fromDTO(dto));
        return responseFactory.created("Se ha creado un nuevo tipo de requerimiento", tipoRequerimientoMapper.toDTO(tipoRequerimiento));
    }

    @PostMapping("/{id}/categoria")
    @Operation(summary = "Agrega una categoría a un tipo (rol ADMIN)")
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
