import { jwtDecode } from "jwt-decode";

const CLAVE_TOKEN = "authToken";
const CLAVES_ANTERIORES = ["user", "userId"];

interface ContenidoToken {
  sub: string;
  id: number;
  exp?: number;
}

export interface Sesion {
  token: string;
  usuarioId: number;
  userName: string;
}

export function leerSesion(): Sesion | null {
  const token = localStorage.getItem(CLAVE_TOKEN);
  if (!token) {
    return null;
  }
  try {
    const { sub, id, exp } = jwtDecode<ContenidoToken>(token);
    if (exp !== undefined && exp * 1000 <= Date.now()) {
      return null;
    }
    return { token, usuarioId: id, userName: sub };
  } catch {
    return null;
  }
}

export function hayTokenGuardado(): boolean {
  return localStorage.getItem(CLAVE_TOKEN) !== null;
}

export function guardarToken(token: string): void {
  localStorage.setItem(CLAVE_TOKEN, token);
}

export function borrarSesion(): void {
  [CLAVE_TOKEN, ...CLAVES_ANTERIORES].forEach((clave) => localStorage.removeItem(clave));
}
