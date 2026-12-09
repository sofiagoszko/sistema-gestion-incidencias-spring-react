import { useEffect, useState } from "react";
import { apiClient, type RespuestaApi } from "../utils/apiClient";
import { mensajeDeError } from "../utils/mensajeError";
import type { Pagina } from "../types/Pagina";
import type { Requerimiento } from "../types/Requerimiento";

export type ParametrosBusqueda = Record<string, string | number | undefined>;

interface Resultado {
  clave: string;
  pagina: Pagina<Requerimiento> | null;
  error: string | null;
}

export function useRequerimientosPaginados(parametros: ParametrosBusqueda) {
  const clave = JSON.stringify(parametros);
  const [resultado, setResultado] = useState<Resultado | null>(null);

  useEffect(() => {
    let activo = true;
    apiClient
      .get<RespuestaApi<Pagina<Requerimiento>>>("/requerimiento/requerimientos", {
        params: JSON.parse(clave),
      })
      .then((respuesta) => {
        if (activo) setResultado({ clave, pagina: respuesta.data.data, error: null });
      })
      .catch((e) => {
        if (activo) setResultado({ clave, pagina: null, error: mensajeDeError(e) });
      });
    return () => {
      activo = false;
    };
  }, [clave]);

  return {
    pagina: resultado?.pagina ?? null,
    error: resultado?.error ?? null,
    cargando: resultado?.clave !== clave,
  };
}
