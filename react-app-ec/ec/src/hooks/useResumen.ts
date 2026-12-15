import { useEffect, useState } from "react";
import { apiClient, type RespuestaApi } from "../utils/apiClient";
import { mensajeDeError } from "../utils/mensajeError";
import type { Resumen } from "../types/Resumen";

export function useResumen() {
  const [resumen, setResumen] = useState<Resumen | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let activo = true;
    apiClient
      .get<RespuestaApi<Resumen>>("/requerimiento/resumen")
      .then((respuesta) => {
        if (activo) setResumen(respuesta.data.data);
      })
      .catch((e) => {
        if (activo) setError(mensajeDeError(e));
      });
    return () => {
      activo = false;
    };
  }, []);

  return { resumen, error };
}
