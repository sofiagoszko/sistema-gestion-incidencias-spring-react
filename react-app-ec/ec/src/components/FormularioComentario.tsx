import { useRef, useState, type FormEvent } from "react";
import { toast } from "react-toastify";
import type { Comentario } from "../types/Comentario";
import { formDataConDatos, seleccionarAdjuntos } from "../utils/adjuntos";
import { apiClient, type RespuestaApi } from "../utils/apiClient";
import { ACCEPT_ADJUNTOS } from "../utils/constantes";
import { mensajeDeError } from "../utils/mensajeError";

interface FormularioComentarioProps {
  requerimientoId: number;
  onCreado: (comentario: Comentario) => void;
}

const FormularioComentario = ({ requerimientoId, onCreado }: FormularioComentarioProps) => {
  const [asunto, setAsunto] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [adjuntos, setAdjuntos] = useState<File[]>([]);
  const [enviando, setEnviando] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleSubmit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    setEnviando(true);
    apiClient
      .post<RespuestaApi<Comentario>>(
        `/requerimiento/${requerimientoId}/comentario`,
        formDataConDatos({ asunto, descripcion }, adjuntos)
      )
      .then((respuesta) => {
        setAsunto("");
        setDescripcion("");
        setAdjuntos([]);
        if (fileInputRef.current) {
          fileInputRef.current.value = "";
        }
        toast("Comentario cargado exitosamente");
        onCreado(respuesta.data.data);
      })
      .catch((error) => toast.error(mensajeDeError(error)))
      .finally(() => setEnviando(false));
  };

  return (
    <form onSubmit={handleSubmit} className="px-2 mb-4">
      <div className="form-group mb-2">
        <label htmlFor="asunto" className="small fw-semibold">
          Asunto
        </label>
        <input
          type="text"
          className="form-control"
          id="asunto"
          value={asunto}
          placeholder="Asunto"
          required
          onChange={(e) => setAsunto(e.target.value)}
        />
      </div>
      <div className="form-group mb-3">
        <label htmlFor="archivos" className="small fw-semibold">
          Archivos adjuntos
        </label>
        <input
          type="file"
          className="form-control"
          id="archivos"
          accept={ACCEPT_ADJUNTOS}
          multiple
          onChange={(e) => setAdjuntos(seleccionarAdjuntos(e.target.files))}
          ref={fileInputRef}
        />
      </div>
      <div className="d-flex gap-2">
        <div className="form-group flex-grow-1">
          <div className="form-floating">
            <textarea
              className="form-control textarea-sm"
              placeholder="Comentario"
              id="comentario"
              value={descripcion}
              rows={1}
              required
              onChange={(e) => setDescripcion(e.target.value)}
            ></textarea>
            <label htmlFor="comentario">Comentario</label>
          </div>
        </div>
        <button type="submit" className="btn btn-login-success text-white px-3" disabled={enviando}>
          Enviar
        </button>
      </div>
    </form>
  );
};

export default FormularioComentario;
