package com.api.sgri.security;

import java.security.Principal;

public record UsuarioAutenticado(Long id, String userName) implements Principal {

    @Override
    public String getName() {
        return userName;
    }
}
