import { Component } from 'react'

/** Si una pantalla falla, muestra un mensaje con opción de recargar en lugar de dejar la página en blanco. */
export default class ErrorBoundary extends Component {
  state = { error: null }

  static getDerivedStateFromError(error) {
    return { error }
  }

  componentDidCatch(error, info) {
    console.error('Error en la interfaz', error, info.componentStack)
  }

  render() {
    if (!this.state.error) return this.props.children
    // Una versión nueva desplegada cambia los nombres de los archivos: recargar lo resuelve.
    const chunk = /Failed to fetch dynamically imported module|Loading chunk/i.test(String(this.state.error))
    return (
      <div className="card state state-error" role="alert">
        <div className="state-icon" aria-hidden="true">!</div>
        <h2>{chunk ? 'Hay una versión nueva de RingPass' : 'Algo salió mal en esta pantalla'}</h2>
        <p>{chunk ? 'Recarga para continuar.' : 'Puedes recargar la página o volver al inicio.'}</p>
        <div className="hero-actions">
          <button type="button" className="btn btn-primary" onClick={() => window.location.reload()}>Recargar</button>
          <a href={import.meta.env.BASE_URL} className="btn btn-ghost">Ir al inicio</a>
        </div>
      </div>
    )
  }
}
