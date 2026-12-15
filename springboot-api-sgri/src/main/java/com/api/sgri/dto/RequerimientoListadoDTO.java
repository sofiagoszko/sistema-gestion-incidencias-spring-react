package com.api.sgri.dto;

public record RequerimientoListadoDTO(
        Long id,
        String codigo,
        String estado,
        String prioridad,
        String codigoTipo,
        String categoriaTipo,
        String asunto,
        String fechaHora,
        UsuarioResumenDTO usuarioEmisor,
        UsuarioResumenDTO usuarioDestinatario) {
}
