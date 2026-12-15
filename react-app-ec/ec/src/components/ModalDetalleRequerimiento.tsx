import { useState } from "react";
import type { Requerimiento } from "../types/Requerimiento";
import ColoresEstado from "../utils/ColoresEstado";
import { descargarArchivo } from "../utils/apiClient";
import { formatearFecha } from "../utils/fechas";
import { useAuth } from "../utils/AuthContext";
import { mensajeDeError } from "../utils/mensajeError";
import { useRequerimiento } from "../hooks/useRequerimiento";
import { toast } from "react-toastify";
import type { Comentario as ComentarioInterface } from "../types/Comentario";
import type { Archivo } from "../types/Archivo";
import Comentario from "./Comentario";
import FormularioComentario from "./FormularioComentario";
import "./ModalDetalleRequerimiento.css";

const descargar = (archivo: Archivo) =>
  descargarArchivo(archivo.url, archivo.nombre).catch((error) => toast.error(mensajeDeError(error)));

const DetalleRequerimiento = ({ requerimiento }: { requerimiento: Requerimiento }) => {
  const [comentarios, setComentarios] = useState<ComentarioInterface[]>(requerimiento.comentarios);
  const [cargarComentario, setCargarComentario] = useState(false);
  const { usuarioId } = useAuth();
  const esParte =
    usuarioId !== null &&
    (requerimiento.usuarioEmisor.id === usuarioId ||
      requerimiento.usuarioDestinatario?.id === usuarioId);

  const agregarComentario = (comentario: ComentarioInterface) => {
    setComentarios((anteriores) => [comentario, ...anteriores]);
    setCargarComentario(false);
  };

  return (
    <div className="row row-gap-5">
      <div className="col-6 border-end">
        <h1 className="mb-5">Datos del requerimiento</h1>
        <div className="row">
          <div className="col-6 mb-3">
            <p>
              <b>Tipo</b>
              <br />
              {requerimiento.tipoRequerimiento.descripcion}
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Categoría</b>
              <br />
              {requerimiento.categoriaTipo}
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Prioridad</b>
              <br />
              <span
                className={`${ColoresEstado[requerimiento.prioridad as keyof typeof ColoresEstado]}`}
              >
                {requerimiento.prioridad}
              </span>
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Estado</b>
              <br />
              {requerimiento.estado}
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Usuario Emisor</b>
              <br />
              {`${requerimiento.usuarioEmisor.nombre} ${requerimiento.usuarioEmisor.apellido}`}
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Usuario Propietario</b>
              <br />
              {requerimiento.usuarioDestinatario
                ? `${requerimiento.usuarioDestinatario.nombre} ${requerimiento.usuarioDestinatario.apellido}`
                : " "}
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Descripción</b>
              <br />
              {requerimiento.descripcion}
            </p>
          </div>
          <div className="col-6 mb-3">
            <p>
              <b>Asunto</b>
              <br />
              {requerimiento.asunto}
            </p>
            <p>
              <b>Fecha y hora de emisión</b>
              <br />
              {formatearFecha(requerimiento.fechaHora)}
            </p>
          </div>
        </div>
      </div>
      <div className="col-6">
        <div className="border-bottom">
          <h1 className="mb-3">Archivos adjuntos</h1>
          <ul className="list-unstyled lista-botones">
            {requerimiento.archivosAdjuntos.length ? (
              requerimiento.archivosAdjuntos.map((archivo) => (
                <li
                  className="bg-light rounded-pill px-4 fw-bold"
                  key={archivo.id}
                >
                  {archivo.nombre}
                  <button
                    type="button"
                    className="btn"
                    aria-label={`Descargar ${archivo.nombre}`}
                    onClick={() => descargar(archivo)}
                  >
                    <i className="bi bi-download"></i>
                  </button>
                </li>
              ))
            ) : (
              <p>No existen archivos adjuntos</p>
            )}
          </ul>
        </div>
        <div>
          <div className="d-flex justify-content-between align-items-center my-3">
            <h1>Comentarios</h1>
            {esParte && (
              <button
                type="button"
                className="btn"
                aria-label="Agregar comentario"
                onClick={() => setCargarComentario(true)}
              >
                <i className="bi bi-plus fs-3"></i>
              </button>
            )}
          </div>
          {esParte && cargarComentario && (
            <FormularioComentario requerimientoId={requerimiento.id} onCreado={agregarComentario} />
          )}
          <ul className="list-unstyled gap-3 d-flex flex-column">
            {comentarios.length ? (
              comentarios.map((comentario) => (
                <Comentario key={comentario.id} comentario={comentario} />
              ))
            ) : (
              <p>No hay comentarios para este requerimiento</p>
            )}
          </ul>
        </div>
      </div>
    </div>
  );
};

interface ModalProps {
  requerimientoId: number;
  codigo: string;
  closeModal: () => void;
}

const ModalDetalleRequerimiento = ({ requerimientoId, codigo, closeModal }: ModalProps) => {
  const { requerimiento, error } = useRequerimiento(requerimientoId);

  return (
    <div
      className="modal modal-detalle fade show d-block"
      role="dialog"
      aria-modal="true"
      aria-labelledby="tituloDetalle"
    >
      <div className="modal-dialog modal-xl">
        <div className="modal-content">
          <div className="modal-header">
            <h1 className="modal-title fs-5" id="tituloDetalle">
              Requerimiento {codigo}
            </h1>
            <button type="button" className="btn-close" aria-label="Cerrar" onClick={closeModal}></button>
          </div>
          <div className="modal-body">
            {error && (
              <div className="alert alert-danger" role="alert">
                {error}
              </div>
            )}
            {!requerimiento && !error && <p className="text-muted">Cargando…</p>}
            {requerimiento && <DetalleRequerimiento requerimiento={requerimiento} />}
          </div>
          <div className="modal-footer d-flex justify-content-center align-items-center my-2">
            <button onClick={closeModal} className="btn btn-login-success text-white px-3">
              Aceptar
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default ModalDetalleRequerimiento;
