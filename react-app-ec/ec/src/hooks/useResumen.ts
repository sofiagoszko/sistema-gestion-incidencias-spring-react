import type { RespuestaApi } from "../utils/apiClient";
import type { Resumen } from "../types/Resumen";
import { useRecurso } from "./useRecurso";

export function useResumen() {
  const { cuerpo, error } = useRecurso<RespuestaApi<Resumen>>("/requerimiento/resumen");
  return { resumen: cuerpo?.data ?? null, error };
}
