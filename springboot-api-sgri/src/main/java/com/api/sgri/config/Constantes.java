package com.api.sgri.config;

public final class Constantes {

    public static final String ESTADO_ABIERTO = "Abierto";
    public static final String ESTADO_ASIGNADO = "Asignado";
    public static final String ESTADO_CERRADO = "Cerrado";
    public static final String ESTADOS_VALIDOS = ESTADO_ABIERTO + "|" + ESTADO_ASIGNADO + "|" + ESTADO_CERRADO;
    public static final String PRIORIDADES_VALIDAS = "Baja|Media|Alta|Urgente";

    public static final int LONGITUD_MAXIMA_TEXTO = 255;
    public static final String MENSAJE_LONGITUD_MAXIMA = "Los datos ingresados no pueden superar los 255 caracteres";

    private Constantes() {
    }
}
