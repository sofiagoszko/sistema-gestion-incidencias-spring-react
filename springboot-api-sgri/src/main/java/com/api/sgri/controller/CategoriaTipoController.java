package com.api.sgri.controller;

import com.api.sgri.dto.CategoriaTipoDTO;
import com.api.sgri.service.CategoriaTipoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Tipos y categorías")
@RestController
@RequestMapping("api/categoria")
public class CategoriaTipoController {

    @Autowired
    private CategoriaTipoService categoriaTipoService;

    @GetMapping("/todas")
    @Operation(summary = "Lista todas las categorías")
    public ResponseEntity<List<CategoriaTipoDTO>> getCategorias() {
        return ResponseEntity.ok(categoriaTipoService.obtenerCategorias());
    }

    @GetMapping("/tipo/{id}")
    @Operation(summary = "Lista las categorías de un tipo")
    public ResponseEntity<List<CategoriaTipoDTO>> getCategoriasPorTipo(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaTipoService.obtenerCategoriasPorTipo(id));
    }
}
