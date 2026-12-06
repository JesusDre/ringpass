/** Indicador de carga centrado con texto accesible. */
export default function Spinner({ label = 'Cargando…' }) {
  return (
    <div className="state" role="status">
      <div className="spinner" aria-hidden="true" />
      <span className="sr-only">{label}</span>
    </div>
  )
}
