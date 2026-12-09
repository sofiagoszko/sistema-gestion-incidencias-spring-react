import { useEffect, useState } from "react";
import { apiClient } from "../utils/apiClient";
import { mensajeDeError } from "../utils/mensajeError";
import type { TipoRequerimiento } from "../types/TipoRequerimiento";

export function useTiposRequerimiento() {
  const [tipos, setTipos] = useState<TipoRequerimiento[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let activo = true;
    apiClient
      .get<TipoRequerimiento[]>("/tipo-requerimiento/tipos")
      .then((respuesta) => {
        if (activo) setTipos(respuesta.data);
      })
      .catch((e) => {
        if (activo) setError(mensajeDeError(e));
      });
    return () => {
      activo = false;
    };
  }, []);

  return { tipos, error };
}
