package com.api.sgri.dto;

import static com.api.sgri.config.Constantes.LONGITUD_MAXIMA_TEXTO;
import static com.api.sgri.config.Constantes.MENSAJE_LONGITUD_MAXIMA;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
public class UsuarioActualizarRequest {

    @NotBlank(message = UsuarioRegistroRequest.CAMPOS_OBLIGATORIOS)
    @Pattern(regexp = UsuarioRegistroRequest.EMAIL_VALIDO, message = UsuarioRegistroRequest.MENSAJE_EMAIL_INVALIDO)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String email;

    @NotBlank(message = UsuarioRegistroRequest.CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String cargo;

    @NotBlank(message = UsuarioRegistroRequest.CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String departamento;

    @ToString.Exclude
    private String password;

    @ToString.Exclude
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String passwordActual;
}
