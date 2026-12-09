export interface Opcion {
  valor: string;
  etiqueta: string;
}

export const MAX_ADJUNTOS = 5;

export const ACCEPT_ADJUNTOS = ".pdf,.doc,.docx,.xls,.xlsx";

export const ESTADOS = ["Abierto", "Asignado", "Cerrado"];

export const PRIORIDADES = ["Baja", "Media", "Alta", "Urgente"];

export const DEPARTAMENTOS: Opcion[] = [
  { valor: "Departamento 2", etiqueta: "Ventas" },
  { valor: "Departamento 3", etiqueta: "Compras" },
  { valor: "Departamento 4", etiqueta: "Contable" },
  { valor: "Departamento 5", etiqueta: "TI" },
];

export const CARGOS: Opcion[] = [
  { valor: "Cargo 1", etiqueta: "Gerente" },
  { valor: "Cargo 2", etiqueta: "Director" },
  { valor: "Cargo 3", etiqueta: "Jefe" },
  { valor: "Cargo 4", etiqueta: "Empleado" },
  { valor: "Cargo 4", etiqueta: "Analista" },
];
