package com.api.sgri.dto;

import lombok.Data;

@Data
public class UsuarioEmpresaDTO {

    private Long id;
    private String nombre;
    private String apellido;
    private String email;
    private String userName;
    private int legajo;
    private String cargo;
    private String departamento;
    private String fotoPerfil;
}
