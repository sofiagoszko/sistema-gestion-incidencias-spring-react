package com.api.sgri.dto;

import java.util.List;

import org.springframework.data.domain.Page;

public record PaginaDTO<T>(List<T> contenido, int pagina, int tamanio, long totalElementos, int totalPaginas) {

    public static <T> PaginaDTO<T> de(Page<T> pagina) {
        return new PaginaDTO<>(pagina.getContent(), pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages());
    }
}
