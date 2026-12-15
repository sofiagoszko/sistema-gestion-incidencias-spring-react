import { toast } from "react-toastify";
import { MAX_ADJUNTOS } from "./constantes";

export function seleccionarAdjuntos(archivos: FileList | null): File[] {
  const seleccionados = Array.from(archivos ?? []);
  if (seleccionados.length > MAX_ADJUNTOS) {
    toast.warn(`Solo se pueden adjuntar ${MAX_ADJUNTOS} archivos. Se descartaron los demás.`);
  }
  return seleccionados.slice(0, MAX_ADJUNTOS);
}

export function formDataConDatos(datos: unknown, archivos: File[]): FormData {
  const formData = new FormData();
  formData.append("datos", new Blob([JSON.stringify(datos)], { type: "application/json" }));
  archivos.forEach((archivo) => formData.append("archivos", archivo));
  return formData;
}
