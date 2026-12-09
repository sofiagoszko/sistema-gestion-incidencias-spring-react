package com.api.sgri.dto;
import static com.api.sgri.config.Constantes.LONGITUD_MAXIMA_TEXTO;
import static com.api.sgri.config.Constantes.MENSAJE_LONGITUD_MAXIMA;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TipoRequerimientoDTO {

    private Long id;
    @NotBlank(message = "El código es obligatorio")
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String codigo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String descripcion;

    private List<@Valid CategoriaTipoDTO> categorias = new ArrayList<>();

    public TipoRequerimientoDTO(){
        
    }

    public TipoRequerimientoDTO(Long id, String codigo, String descripcion, List<CategoriaTipoDTO> categorias) {
        this.id = id;
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.categorias = (categorias != null) ? categorias : new ArrayList<>();
    }

    public void nuevaCategoria(CategoriaTipoDTO categoria){
        if (this.categorias == null) {
            this.categorias = new ArrayList<>();
        }
        this.categorias.add(categoria);
    }

}
