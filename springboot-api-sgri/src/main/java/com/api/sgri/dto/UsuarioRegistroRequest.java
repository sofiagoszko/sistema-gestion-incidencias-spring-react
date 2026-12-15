package com.api.sgri.dto;

import static com.api.sgri.config.Constantes.LONGITUD_MAXIMA_TEXTO;
import static com.api.sgri.config.Constantes.MENSAJE_LONGITUD_MAXIMA;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
public class UsuarioRegistroRequest {

    static final String CAMPOS_OBLIGATORIOS = "Todos los campos son obligatorios";
    static final String EMAIL_VALIDO = "^[^@\\s]{1,64}@[^@\\s]{1,189}\\.[^@\\s]{1,63}$";
    static final String MENSAJE_EMAIL_INVALIDO = "El email no tiene un formato válido";

    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String nombre;

    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String apellido;

    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    @Pattern(regexp = EMAIL_VALIDO, message = MENSAJE_EMAIL_INVALIDO)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String email;

    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String userName;

    @NotNull(message = CAMPOS_OBLIGATORIOS)
    @Positive(message = "El legajo debe ser un número positivo")
    private Integer legajo;

    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String cargo;

    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA)
    private String departamento;

    @ToString.Exclude
    @NotBlank(message = CAMPOS_OBLIGATORIOS)
    private String password;
}
