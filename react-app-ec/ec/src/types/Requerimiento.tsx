import { Archivo } from "./Archivo";
import { UsuarioResumen } from "./UsuarioResumen";
import { TipoRequerimiento } from "./TipoRequerimiento";
import { Comentario } from "./Comentario";

export interface Requerimiento {
  id: number;
  archivosAdjuntos: Archivo[];
  codigo: string;
  estado: string;
  prioridad: string;
  tipoRequerimiento: TipoRequerimiento;
  usuarioDestinatario: UsuarioResumen | null;
  usuarioEmisor: UsuarioResumen;
  fechaHora: string;
  asunto: string;
  categoriaTipo: string;
  comentarios: Comentario[];
  descripcion: string;
}

export interface RequerimientoListado {
  id: number;
  codigo: string;
  estado: string;
  prioridad: string;
  codigoTipo: string;
  categoriaTipo: string;
  asunto: string;
  fechaHora: string;
  usuarioEmisor: UsuarioResumen;
  usuarioDestinatario: UsuarioResumen | null;
}
