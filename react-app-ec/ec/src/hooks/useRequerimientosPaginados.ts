import type { RespuestaApi } from "../utils/apiClient";
import type { Pagina } from "../types/Pagina";
import type { RequerimientoListado } from "../types/Requerimiento";
import { useRecurso, type Parametros } from "./useRecurso";

export function useRequerimientosPaginados(parametros: Parametros) {
  const { cuerpo, error, cargando } = useRecurso<RespuestaApi<Pagina<RequerimientoListado>>>(
    "/requerimiento/requerimientos",
    parametros
  );
  return { pagina: cuerpo?.data ?? null, error, cargando };
}
