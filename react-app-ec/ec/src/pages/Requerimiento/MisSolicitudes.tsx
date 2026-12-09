import Layout from "../../components/Layout";
import ListadoRequerimientos from "../../components/ListadoRequerimientos";
import { useAuth } from "../../utils/AuthContext";

const MisSolicitudes = () => {
  const { usuarioId } = useAuth();

  return (
    <Layout>
      {usuarioId !== null && (
        <ListadoRequerimientos
          titulo="Mis Solicitudes"
          campoUsuario="destinatario"
          etiquetaFiltroUsuario="Destinatario"
          etiquetaColumnaUsuario="Asignado a"
          filtroFijo={{ emisor: usuarioId }}
          rutaEdicion="/requerimiento/mis-solicitudes"
        />
      )}
    </Layout>
  );
};

export default MisSolicitudes;
