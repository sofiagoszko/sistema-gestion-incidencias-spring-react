import type { ReactNode } from "react";
import { useAuth } from "../utils/AuthContext";
import { NavLink } from "react-router";
import "./Layout.css";
import imagenPerfil from "../SERGI_fondo_blanco.jpeg";
import { ToastContainer } from 'react-toastify';

function Layout({ children }: { children: ReactNode }) {
  return (
    <>
      <header className="layout__header mx-4 my-3 gap-3">
        <UserCard />
        <NavCard />
      </header>
      <main className="d-flex flex-column flex-grow-1">{children}
      <ToastContainer aria-label="toast"/>
      </main>
    </>
  );
}

const UserCard = () => {
  const { logout, userName, usuarioId } = useAuth();

  return (
    <div className="card__user d-flex align-items-center gap-3 px-3 py-2 rounded-4 shadow-sm">
      <img
        src={imagenPerfil}
        alt="Imagen de perfil"
        className="card__user-foto-perfil rounded-circle border"
      />
      <div>
        <p className="fw-semibold mb-1">{userName}</p>
        <div className="d-flex gap-2 small text-nowrap">
          <NavLink to={`/usuario/${usuarioId}`} className="text-decoration-none text-black">
            Mi cuenta
          </NavLink>
          {" "}
          |{" "}
          <button
            onClick={logout}
            className="p-0 text-decoration-none text-black bg-transparent border-0"
          >
            Cerrar sesión
          </button>
        </div>
      </div>
    </div>
  );
};

const baseButtonStyle = "btn btn__menu d-flex flex-column align-items-center justify-content-center";

const NavCard = () => (
  <nav className="menu rounded-4 shadow-sm p-2">
    <NavLink to="/home" className={baseButtonStyle}>
      <i className="bi bi-house"></i>
      Inicio
    </NavLink>
    <NavLink to="/requerimiento/nuevo" className={baseButtonStyle}>
      <i className="bi bi-ticket-perforated"></i>
      Nuevo requerimiento
    </NavLink>
    <NavLink to="/requerimiento/mis-asignaciones" className={baseButtonStyle}>
      <i className="bi bi-list-ul"></i>
      Mis Asignaciones
    </NavLink>
    <NavLink to="/requerimiento/mis-solicitudes" className={baseButtonStyle}>
      <i className="bi bi-pencil-square"></i>
      Mis Solicitudes
    </NavLink>
    <NavLink to="/requerimiento/solicitudes" className={baseButtonStyle}>
      <i className="bi bi-search"></i>
      Explorar Solicitudes
    </NavLink>
  </nav>
);

export default Layout;
