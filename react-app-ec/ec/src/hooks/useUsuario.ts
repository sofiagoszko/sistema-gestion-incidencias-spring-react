import type { RespuestaApi } from "../utils/apiClient";
import type { Usuario } from "../types/Usuario";
import { useRecurso } from "./useRecurso";

export function useUsuario(id: number | string) {
  const { cuerpo, error } = useRecurso<RespuestaApi<Usuario>>(`/usuario-empresa/usuarios/${id}`);
  return { usuario: cuerpo?.data ?? null, error };
}
