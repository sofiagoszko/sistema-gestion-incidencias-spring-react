package com.api.sgri.dto;

import static com.api.sgri.config.Constantes.LONGITUD_MAXIMA_TEXTO;
import static com.api.sgri.config.Constantes.MENSAJE_LONGITUD_MAXIMA;

import com.api.sgri.model.TipoRequerimiento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoriaTipoDTO {
    
    private Long id;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String descripcion;


    public CategoriaTipoDTO(){
        
    }

    public CategoriaTipoDTO(Long id, String descripcion, TipoRequerimiento tipoRequerimiento) {
        this.id = id;
        this.descripcion = descripcion;
    }

    
}
