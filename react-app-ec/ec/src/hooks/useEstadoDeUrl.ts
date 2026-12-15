import { useSearchParams } from "react-router";
import { ESTADOS } from "../utils/constantes";

export function useEstadoDeUrl(): string {
  const [parametros] = useSearchParams();
  const estado = parametros.get("estado") ?? "";
  return ESTADOS.includes(estado) ? estado : "";
}
