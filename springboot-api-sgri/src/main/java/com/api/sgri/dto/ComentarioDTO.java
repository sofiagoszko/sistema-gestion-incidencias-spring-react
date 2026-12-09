package com.api.sgri.dto;

import java.util.List;

import lombok.Data;

@Data
public class ComentarioDTO {

    private Long id;
    private String asunto;
    private String descripcion;
    private String fecha_hora;
    private UsuarioResumenDTO usuarioEmisorComentario;
    private Long requerimiento;
    private List<ArchivoDTO> archivosComentario;
}
