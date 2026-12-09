import Layout from "../../components/Layout";
import ListadoRequerimientos from "../../components/ListadoRequerimientos";

const ExplorarSolicitudes = () => (
  <Layout>
    <ListadoRequerimientos
      titulo="Explorar Solicitudes"
      campoUsuario="destinatario"
      etiquetaFiltroUsuario="Propietario"
      etiquetaColumnaUsuario="Propietario"
      conFechas
    />
  </Layout>
);

export default ExplorarSolicitudes;
