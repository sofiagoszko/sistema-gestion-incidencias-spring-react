import { Categoria } from "./Categoria";

export interface TipoRequerimiento {
  id: number;
  codigo: string;
  descripcion: string;
  categorias: Categoria[];
}
