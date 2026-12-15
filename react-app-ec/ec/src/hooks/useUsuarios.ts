import type { RespuestaApi } from "../utils/apiClient";
import type { UsuarioResumen } from "../types/UsuarioResumen";
import { useRecurso } from "./useRecurso";

export function useUsuarios() {
  const { cuerpo, error } = useRecurso<RespuestaApi<UsuarioResumen[]>>("/usuario-empresa/usuarios");
  return { usuarios: cuerpo?.data ?? [], error };
}
