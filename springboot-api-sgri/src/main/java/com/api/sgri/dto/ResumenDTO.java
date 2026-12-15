package com.api.sgri.dto;

public record ResumenDTO(Solicitudes solicitudes, Asignaciones asignaciones) {

    public record Solicitudes(long abiertas, long asignadas, long cerradas) {
    }

    public record Asignaciones(long pendientes, long cerradas) {
    }
}
