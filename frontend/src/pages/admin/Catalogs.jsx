import { useSearchParams } from 'react-router-dom'
import CatalogManager from '../../components/CatalogManager.jsx'
import { CATALOGS } from './catalogConfigs.jsx'

/** Catálogos del SuperAdmin en pestañas. La pestaña activa queda en la URL (?tab=...). */
export default function Catalogs() {
  const [params, setParams] = useSearchParams()
  const current = CATALOGS.find((c) => c.key === params.get('tab')) ?? CATALOGS[0]

  const onKeyDown = (e) => {
    const i = CATALOGS.indexOf(current)
    const next = e.key === 'ArrowRight' ? i + 1 : e.key === 'ArrowLeft' ? i - 1 : null
    if (next === null) return
    const target = CATALOGS[(next + CATALOGS.length) % CATALOGS.length]
    setParams({ tab: target.key }, { replace: true })
    document.getElementById(`tab-${target.key}`)?.focus()
  }

  return (
    <>
      <header className="page-header">
        <h1>Catálogos</h1>
        <p>Recintos, tipos de zona y métodos de pago que usan los organizadores y aficionados.</p>
      </header>
      <div className="tabs" role="tablist" aria-label="Catálogos" onKeyDown={onKeyDown}>
        {CATALOGS.map((c) => (
          <button
            key={c.key}
            id={`tab-${c.key}`}
            type="button"
            role="tab"
            aria-selected={c === current}
            aria-controls={`panel-${c.key}`}
            tabIndex={c === current ? 0 : -1}
            className="tab"
            onClick={() => setParams({ tab: c.key }, { replace: true })}
          >
            {c.tab}
          </button>
        ))}
      </div>
      <section id={`panel-${current.key}`} role="tabpanel" aria-labelledby={`tab-${current.key}`} className="card">
        <CatalogManager key={current.key} config={current} />
      </section>
    </>
  )
}
