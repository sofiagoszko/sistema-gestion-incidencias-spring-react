interface PaginacionProps {
  pagina: number;
  totalPaginas: number;
  onCambiar: (pagina: number) => void;
}

const PAGINAS_A_CADA_LADO = 2;

const Paginacion = ({ pagina, totalPaginas, onCambiar }: PaginacionProps) => {
  if (totalPaginas <= 1) {
    return null;
  }

  const primera = Math.max(0, pagina - PAGINAS_A_CADA_LADO);
  const ultima = Math.min(totalPaginas - 1, pagina + PAGINAS_A_CADA_LADO);
  const numeros = Array.from({ length: ultima - primera + 1 }, (_, i) => primera + i);
  const esPrimera = pagina === 0;
  const esUltima = pagina >= totalPaginas - 1;

  return (
    <nav aria-label="Paginación">
      <ul className="pagination pagination-sm">
        <li className={`page-item ${esPrimera ? "disabled" : ""}`}>
          <button
            className="page-link"
            onClick={() => onCambiar(pagina - 1)}
            disabled={esPrimera}
            aria-label="Anterior"
          >
            <span aria-hidden="true">&laquo;</span>
          </button>
        </li>
        {numeros.map((numero) => (
          <li key={numero} className={`page-item ${numero === pagina ? "active" : ""}`}>
            <button className="page-link" onClick={() => onCambiar(numero)}>
              {numero + 1}
            </button>
          </li>
        ))}
        <li className={`page-item ${esUltima ? "disabled" : ""}`}>
          <button
            className="page-link"
            onClick={() => onCambiar(pagina + 1)}
            disabled={esUltima}
            aria-label="Siguiente"
          >
            <span aria-hidden="true">&raquo;</span>
          </button>
        </li>
      </ul>
    </nav>
  );
};

export default Paginacion;
