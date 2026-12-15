export interface Resumen {
  solicitudes: {
    abiertas: number;
    asignadas: number;
    cerradas: number;
  };
  asignaciones: {
    pendientes: number;
    cerradas: number;
  };
}
