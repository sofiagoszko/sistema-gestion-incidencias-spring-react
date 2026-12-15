import type { RespuestaApi } from "../utils/apiClient";
import type { Requerimiento } from "../types/Requerimiento";
import { useRecurso } from "./useRecurso";

export function useRequerimiento(id: number | string) {
  const { cuerpo, error } = useRecurso<RespuestaApi<Requerimiento>>(`/requerimiento/requerimientos/${id}`);
  return { requerimiento: cuerpo?.data ?? null, error };
}
