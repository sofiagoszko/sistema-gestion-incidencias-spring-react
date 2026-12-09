import Layout from "../../components/Layout";
import ListadoRequerimientos from "../../components/ListadoRequerimientos";
import { useAuth } from "../../utils/AuthContext";

const MisAsignaciones = () => {
  const { usuarioId } = useAuth();

  return (
    <Layout>
      {usuarioId !== null && (
        <ListadoRequerimientos
          titulo="Mis Asignaciones"
          campoUsuario="emisor"
          etiquetaFiltroUsuario="Asignado por"
          etiquetaColumnaUsuario="Asignado por"
          filtroFijo={{ destinatario: usuarioId }}
          rutaEdicion="/requerimiento/mis-asignaciones"
        />
      )}
    </Layout>
  );
};

export default MisAsignaciones;
