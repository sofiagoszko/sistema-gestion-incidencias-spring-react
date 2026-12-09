import { useState } from "react";
import { Comentario as ComentarioInterface } from "../types/Comentario";
import { Download } from "lucide-react";
import { toast } from "react-toastify";
import { descargarArchivo } from "../utils/apiClient";
import { formatearFecha } from "../utils/fechas";
import { mensajeDeError } from "../utils/mensajeError";

interface ComentarioProps {
  comentario: ComentarioInterface;
}

const Comentario = ({ comentario }: ComentarioProps) => {
  const [openComentario, setOpenComentario] = useState(false);

  return (
    <li
      className="bg-light rounded-3 px-4 fw-normal d-flex flex-column py-3"
      key={comentario.id}
    >
      <div className="d-flex items-center justify-content-between w-100">
        <p className="mb-0 fw-semibold">
          {`${comentario.usuarioEmisorComentario.nombre} ${comentario.usuarioEmisorComentario.apellido}  - ${formatearFecha(comentario.fecha_hora)} ${comentario.asunto}`}
        </p>
        <button
          className="btn"
          onClick={() => setOpenComentario(!openComentario)}
        >
          <i className={`bi ${openComentario ? "bi-eye-slash" : "bi-eye"}`}></i>
        </button>
      </div>
      {openComentario && (
        <>
          <p className="fw-normal small">{comentario.descripcion}</p>
          {comentario.archivosComentario.length ? (
            <ul className="list-unstyled">
              {comentario.archivosComentario.map((archivo) => (
                <li key={archivo.id}>
                  <button
                    type="button"
                    className="btn btn-link text-decoration-none p-0"
                    onClick={() =>
                      descargarArchivo(archivo.url, archivo.nombre).catch((error) =>
                        toast.error(mensajeDeError(error))
                      )
                    }
                  >
                    <Download
                      className="me-2"
                      style={{ width: "16px", height: "16px" }}
                    />
                    {archivo.nombre}
                  </button>
                </li>
              ))}
            </ul>
          ) : (
            <></>
          )}
        </>
      )}
    </li>
  );
};
export default Comentario;
