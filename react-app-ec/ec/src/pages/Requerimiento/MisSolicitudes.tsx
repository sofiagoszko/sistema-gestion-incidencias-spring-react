import Layout from "../../components/Layout";
import ListadoRequerimientos from "../../components/ListadoRequerimientos";
import { useEstadoDeUrl } from "../../hooks/useEstadoDeUrl";
import { useAuth } from "../../utils/AuthContext";

const MisSolicitudes = () => {
  const { usuarioId } = useAuth();
  const estadoInicial = useEstadoDeUrl();

  return (
    <Layout>
      {usuarioId !== null && (
        <ListadoRequerimientos
          key={estadoInicial}
          titulo="Mis Solicitudes"
          campoUsuario="destinatario"
          etiquetaFiltroUsuario="Destinatario"
          etiquetaColumnaUsuario="Asignado a"
          filtroFijo={{ emisor: usuarioId }}
          estadoInicial={estadoInicial}
          rutaEdicion="/requerimiento/mis-solicitudes"
        />
      )}
    </Layout>
  );
};

export default MisSolicitudes;
