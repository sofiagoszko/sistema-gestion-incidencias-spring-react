const CON_ZONA_HORARIA = /(Z|[+-]\d{2}:\d{2})$/i;

export function fechaDelServidor(valor: string): Date {
  return new Date(CON_ZONA_HORARIA.test(valor) ? valor : `${valor}Z`);
}

export function formatearFecha(valor: string): string {
  const fecha = fechaDelServidor(valor);
  return Number.isNaN(fecha.getTime()) ? "" : fecha.toLocaleDateString();
}

function inicioDeDiaLocal(fecha: string, diasDespues: number): string {
  const [anio, mes, dia] = fecha.split("-").map(Number);
  return new Date(anio, mes - 1, dia + diasDespues).toISOString();
}

export function inicioDelDia(fecha: string): string {
  return inicioDeDiaLocal(fecha, 0);
}

export function inicioDelDiaSiguiente(fecha: string): string {
  return inicioDeDiaLocal(fecha, 1);
}
