import { useEffect, useRef } from 'react'
import { useLocation } from 'react-router-dom'

/**
 * Al cambiar de página: título de la pestaña según el encabezado, scroll arriba y foco en el
 * contenido para que los lectores de pantalla anuncien la página nueva.
 */
export default function RouteFocus() {
  const { pathname } = useLocation()
  const first = useRef(true)

  useEffect(() => {
    const update = () => {
      const h1 = document.querySelector('main h1')
      document.title = h1 ? `${h1.textContent.trim()} · RingPass` : 'RingPass'
    }
    // Las páginas cargan datos: se actualiza el título cuando aparece el encabezado.
    update()
    const observer = new MutationObserver(update)
    const main = document.getElementById('contenido')
    if (main) observer.observe(main, { childList: true, subtree: true, characterData: true })
    if (!first.current) {
      window.scrollTo(0, 0)
      main?.focus({ preventScroll: true })
    }
    first.current = false
    return () => observer.disconnect()
  }, [pathname])

  return null
}
