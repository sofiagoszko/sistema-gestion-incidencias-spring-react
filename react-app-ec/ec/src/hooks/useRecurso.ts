import { useEffect, useState } from "react";
import { apiClient } from "../utils/apiClient";
import { mensajeDeError } from "../utils/mensajeError";

export type Parametros = Record<string, string | number | undefined>;

interface Resultado<T> {
  clave: string;
  cuerpo: T | null;
  error: string | null;
}

export function useRecurso<T>(ruta: string, parametros: Parametros = {}) {
  const clave = JSON.stringify([ruta, parametros]);
  const [resultado, setResultado] = useState<Resultado<T> | null>(null);

  useEffect(() => {
    let activo = true;
    const [url, params] = JSON.parse(clave) as [string, Parametros];
    apiClient
      .get<T>(url, { params })
      .then((respuesta) => {
        if (activo) setResultado({ clave, cuerpo: respuesta.data, error: null });
      })
      .catch((e) => {
        if (activo) setResultado({ clave, cuerpo: null, error: mensajeDeError(e) });
      });
    return () => {
      activo = false;
    };
  }, [clave]);

  return {
    cuerpo: resultado?.cuerpo ?? null,
    error: resultado?.error ?? null,
    cargando: resultado?.clave !== clave,
  };
}
