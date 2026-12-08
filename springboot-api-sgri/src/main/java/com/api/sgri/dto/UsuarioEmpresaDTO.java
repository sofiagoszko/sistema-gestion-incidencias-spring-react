package com.api.sgri.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.ToString;

@Data
public class UsuarioEmpresaDTO {

    private Long id;
    private String nombre;
    private String apellido;
    private String email;
    @ToString.Exclude
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String userName;
    private int legajo;
    private String cargo;
    private String departamento;
    private String fotoPerfil;

    public UsuarioEmpresaDTO(){
        
    }

    public UsuarioEmpresaDTO(Long id, String nombre, String apellido, String email, String password, String userName,
                            int legajo, String cargo, String departamento) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.password = password;
        this.userName = userName;
        this.legajo = legajo;
        this.cargo = cargo;
        this.departamento = departamento;
    }

}
