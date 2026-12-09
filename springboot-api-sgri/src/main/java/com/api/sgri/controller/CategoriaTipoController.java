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

@RestController
@RequestMapping("api/categoria")
public class CategoriaTipoController {

    @Autowired
    private CategoriaTipoService categoriaTipoService;

    @GetMapping("/todas")
    public ResponseEntity<List<CategoriaTipoDTO>> getCategorias() {
        return ResponseEntity.ok(categoriaTipoService.obtenerCategorias());
    }

    @GetMapping("/tipo/{id}")
    public ResponseEntity<List<CategoriaTipoDTO>> getCategoriasPorTipo(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaTipoService.obtenerCategoriasPorTipo(id));
    }
}
