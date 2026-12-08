import axios from "axios";

const SIN_CONEXION = "No se pudo conectar con el servidor. Intentá de nuevo en unos minutos.";
const SERVICIO_NO_DISPONIBLE = "El servicio no se encuentra disponible. Intentá de nuevo más tarde.";
const SESION_INVALIDA = "Tu sesión no es válida. Iniciá sesión nuevamente.";
const SIN_PERMISO = "No tenés permiso para realizar esta acción.";
const DATOS_INVALIDOS = "Revisá los datos ingresados.";

function mensajeDelBackend(body: unknown): string | null {
  if (typeof body !== "object" || body === null || !("userFriendlyMessage" in body)) {
    return null;
  }
  const { userFriendlyMessage } = body;
  return typeof userFriendlyMessage === "string" && userFriendlyMessage.trim() !== ""
    ? userFriendlyMessage
    : null;
}

export function mensajeDeRespuesta(status: number, body: unknown): string {
  if (status >= 500) {
    return SERVICIO_NO_DISPONIBLE;
  }
  if (status === 401) {
    return SESION_INVALIDA;
  }
  if (status === 403) {
    return mensajeDelBackend(body) ?? SIN_PERMISO;
  }
  return mensajeDelBackend(body) ?? DATOS_INVALIDOS;
}

export function mensajeDeError(error: unknown): string {
  if (axios.isAxiosError(error) && error.response) {
    return mensajeDeRespuesta(error.response.status, error.response.data);
  }
  return SIN_CONEXION;
}
