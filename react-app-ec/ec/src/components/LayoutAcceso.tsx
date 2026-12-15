import type { ReactNode } from "react";
import logo from "../SERGI_fondo_blanco.jpeg";
import "./LayoutAcceso.css";

interface LayoutAccesoProps {
  titulo: string;
  descripcion: string;
  ancho?: boolean;
  children: ReactNode;
}

const LayoutAcceso = ({ titulo, descripcion, ancho = false, children }: LayoutAccesoProps) => (
  <main className="acceso" data-bs-theme="dark">
    <div className={`acceso__marca d-flex align-items-center gap-2 ${ancho ? "acceso__marca--ancho" : ""}`}>
      <img src={logo} alt="" className="acceso__logo rounded-circle" />
      <span className="fs-5 fw-semibold">SGRI</span>
    </div>
    <div className={`acceso__contenido ${ancho ? "acceso__contenido--ancho" : ""}`}>
      <section>
        <span className="acceso__etiqueta">Requerimientos e incidencias</span>
        <h1 className="acceso__titulo">{titulo}</h1>
        <p className="acceso__descripcion">{descripcion}</p>
      </section>
      <section>{children}</section>
    </div>
  </main>
);

export default LayoutAcceso;
