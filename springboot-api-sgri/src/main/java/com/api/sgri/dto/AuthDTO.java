package com.api.sgri.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.ToString;

@Data
public class AuthDTO {

    static final String DATOS_REQUERIDOS = "usuario y password son requeridos";

    @NotBlank(message = DATOS_REQUERIDOS)
    private String userName;
    @ToString.Exclude
    @NotBlank(message = DATOS_REQUERIDOS)
    private String password;

    public AuthDTO(String userName, String password) {
        this.userName = userName;
        this.password = password;
    }

    public String getUserName() {
        return userName;
    }

    public String getPassword() {
        return password;
    }
}
