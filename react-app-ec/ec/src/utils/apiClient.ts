import axios from "axios";
import { borrarSesion, hayTokenGuardado, leerSesion } from "./sesion";

export interface RespuestaApi<T> {
  status: string;
  statusCode: number;
  message: string;
  userFriendlyMessage: string | null;
  data: T;
}

let alExpirarSesion: () => void = () => {};

export function registrarSesionExpirada(manejador: () => void): void {
  alExpirarSesion = manejador;
}

const BASE_API: string = import.meta.env.VITE_API_URL.replace(/\/+$/, "");

export const apiClient = axios.create({
  baseURL: BASE_API,
});

apiClient.interceptors.request.use((config) => {
  const sesion = leerSesion();
  if (sesion) {
    config.headers.Authorization = `Bearer ${sesion.token}`;
  } else if (hayTokenGuardado()) {
    borrarSesion();
    alExpirarSesion();
  }
  return config;
});

apiClient.interceptors.response.use(
  (respuesta) => respuesta,
  (error) => {
    if (
      axios.isAxiosError(error) &&
      error.response?.status === 401 &&
      error.config?.headers?.Authorization
    ) {
      borrarSesion();
      alExpirarSesion();
    }
    return Promise.reject(error);
  }
);

async function cuerpoDeError(datos: Blob): Promise<unknown> {
  try {
    return JSON.parse(await datos.text());
  } catch {
    return null;
  }
}

export async function descargarArchivo(url: string, nombre: string): Promise<void> {
  if (!url.startsWith(`${BASE_API}/`)) {
    throw new Error("La URL de descarga no pertenece a la API");
  }
  try {
    const respuesta = await apiClient.get<Blob>(url.slice(BASE_API.length), {
      responseType: "blob",
    });
    const objeto = URL.createObjectURL(respuesta.data);
    const enlace = document.createElement("a");
    enlace.href = objeto;
    enlace.download = nombre;
    document.body.appendChild(enlace);
    enlace.click();
    enlace.remove();
    setTimeout(() => URL.revokeObjectURL(objeto), 0);
  } catch (error) {
    if (axios.isAxiosError(error) && error.response?.data instanceof Blob) {
      error.response.data = await cuerpoDeError(error.response.data);
    }
    throw error;
  }
}
