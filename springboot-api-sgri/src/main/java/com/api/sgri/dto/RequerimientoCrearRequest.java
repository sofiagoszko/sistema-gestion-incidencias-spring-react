package com.api.sgri.dto;

import static com.api.sgri.config.Constantes.LONGITUD_MAXIMA_TEXTO;
import static com.api.sgri.config.Constantes.MENSAJE_LONGITUD_MAXIMA;
import static com.api.sgri.config.Constantes.PRIORIDADES_VALIDAS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RequerimientoCrearRequest {

    @NotBlank(message = "El asunto es obligatorio")
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String asunto;

    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String descripcion;

    @NotBlank(message = "La prioridad es obligatoria")
    @Pattern(regexp = PRIORIDADES_VALIDAS, message = "La prioridad no es válida")
    private String prioridad;

    @NotBlank(message = "La categoría es obligatoria")
    private String categoriaTipo;

    @NotNull(message = "El tipo de requerimiento es obligatorio")
    private Long tipoRequerimiento;

    private Long usuarioDestinatario;
}
