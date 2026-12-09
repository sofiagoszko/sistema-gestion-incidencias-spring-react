import { useEffect, useState } from "react";
import { apiClient, type RespuestaApi } from "../utils/apiClient";
import { mensajeDeError } from "../utils/mensajeError";
import type { UsuarioResumen } from "../types/UsuarioResumen";

export function useUsuarios() {
  const [usuarios, setUsuarios] = useState<UsuarioResumen[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let activo = true;
    apiClient
      .get<RespuestaApi<UsuarioResumen[]>>("/usuario-empresa/usuarios")
      .then((respuesta) => {
        if (activo) setUsuarios(respuesta.data.data);
      })
      .catch((e) => {
        if (activo) setError(mensajeDeError(e));
      });
    return () => {
      activo = false;
    };
  }, []);

  return { usuarios, error };
}
