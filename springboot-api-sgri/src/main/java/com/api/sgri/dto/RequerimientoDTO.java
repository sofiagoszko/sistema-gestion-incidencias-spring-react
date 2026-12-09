package com.api.sgri.dto;

import java.util.List;

import lombok.Data;

@Data
public class RequerimientoDTO {

    private Long id;
    private String estado;
    private String prioridad;
    private String fechaHora;
    private String asunto;
    private String descripcion;
    private String codigo;
    private String categoriaTipo;
    private TipoRequerimientoDTO tipoRequerimiento;
    private UsuarioResumenDTO usuarioEmisor;
    private UsuarioResumenDTO usuarioDestinatario;
    private List<ComentarioDTO> comentarios;
    private List<ArchivoDTO> archivosAdjuntos;
}
