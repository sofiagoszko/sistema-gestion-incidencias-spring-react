import type { TipoRequerimiento } from "../types/TipoRequerimiento";
import { useRecurso } from "./useRecurso";

export function useTiposRequerimiento() {
  const { cuerpo, error } = useRecurso<TipoRequerimiento[]>("/tipo-requerimiento/tipos");
  return { tipos: cuerpo ?? [], error };
}
