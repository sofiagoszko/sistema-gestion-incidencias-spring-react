import type { Opcion } from "../utils/constantes";

interface SelectOpcionesProps {
  id: string;
  etiqueta: string;
  textoVacio: string;
  opciones: Opcion[];
  valor: string;
  onCambiar: (valor: string) => void;
  requerido?: boolean;
}

const SelectOpciones = ({
  id,
  etiqueta,
  textoVacio,
  opciones,
  valor,
  onCambiar,
  requerido = false,
}: SelectOpcionesProps) => (
  <div className="mb-3 col-12 col-md-6">
    <label htmlFor={id} className="form-label">
      {etiqueta} {requerido && <span className="text-danger">*</span>}
    </label>
    <select
      id={id}
      name={id}
      className="form-select"
      value={valor}
      onChange={(e) => onCambiar(e.target.value)}
      required={requerido}
    >
      <option value="">{textoVacio}</option>
      {opciones.map((opcion) => (
        <option value={opcion.valor} key={opcion.valor}>
          {opcion.etiqueta}
        </option>
      ))}
    </select>
  </div>
);

export default SelectOpciones;
