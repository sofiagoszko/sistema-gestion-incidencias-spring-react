import Layout from "../../components/Layout";
import ListadoRequerimientos from "../../components/ListadoRequerimientos";
import { useEstadoDeUrl } from "../../hooks/useEstadoDeUrl";
import { useAuth } from "../../utils/AuthContext";

const MisAsignaciones = () => {
  const { usuarioId } = useAuth();
  const estadoInicial = useEstadoDeUrl();

  return (
    <Layout>
      {usuarioId !== null && (
        <ListadoRequerimientos
          key={estadoInicial}
          titulo="Mis Asignaciones"
          campoUsuario="emisor"
          etiquetaFiltroUsuario="Asignado por"
          etiquetaColumnaUsuario="Asignado por"
          filtroFijo={{ destinatario: usuarioId }}
          estadoInicial={estadoInicial}
          rutaEdicion="/requerimiento/mis-asignaciones"
        />
      )}
    </Layout>
  );
};

export default MisAsignaciones;
