export const MENSAJE_PASSWORD_INSEGURA =
  "La contraseña debe tener al menos 8 caracteres, una minúscula, una mayúscula, un número y un carácter especial";

const PASSWORD_SEGURA = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/;
const PASSWORD_MAX_BYTES = 72;
const LEGAJO_MAXIMO = 2147483647;

export function validarLegajo(legajo: string): string | null {
  if (!/^\d+$/.test(legajo) || Number(legajo) <= 0 || Number(legajo) > LEGAJO_MAXIMO) {
    return "El legajo debe ser un número entero positivo";
  }
  return null;
}

export function validarPassword(password: string): string | null {
  if (new TextEncoder().encode(password).length > PASSWORD_MAX_BYTES) {
    return "La contraseña no puede superar los 72 caracteres";
  }
  if (!PASSWORD_SEGURA.test(password)) {
    return MENSAJE_PASSWORD_INSEGURA;
  }
  return null;
}
