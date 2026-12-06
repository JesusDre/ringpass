import useOnline from '../hooks/useOnline.js'

/** Aviso fijo cuando no hay conexión (RF-44). */
export default function OfflineBanner() {
  const online = useOnline()
  if (online) return null
  return (
    <div className="offline-banner" role="status">
      <strong>Estás sin conexión.</strong> Puedes ver tus boletos guardados; comprar, donar y validar se activan al
      volver la conexión.
    </div>
  )
}
