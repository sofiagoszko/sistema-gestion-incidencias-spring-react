package com.api.sgri.dto;

import static com.api.sgri.config.Constantes.ESTADOS_VALIDOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class RequerimientoActualizarRequest {

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(regexp = ESTADOS_VALIDOS, message = "El estado no es válido")
    private String estado;

    private Long usuarioDestinatario;
}
