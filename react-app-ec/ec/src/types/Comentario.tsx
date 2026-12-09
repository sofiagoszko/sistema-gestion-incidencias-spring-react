import { Archivo } from "./Archivo";
import { UsuarioResumen } from "./UsuarioResumen";

export interface Comentario {
  id: number;
  asunto: string;
  descripcion: string;
  fecha_hora: string;
  usuarioEmisorComentario: UsuarioResumen;
  requerimiento: number;
  archivosComentario: Archivo[];
}
