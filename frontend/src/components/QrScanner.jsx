import { useEffect, useRef, useState } from 'react'

/**
 * Lee códigos QR con la cámara usando BarcodeDetector del navegador (Chrome/Edge en Android y escritorio).
 * Si no está disponible, la taquilla usa la captura manual.
 */
export default function QrScanner({ onCode, paused }) {
  const video = useRef(null)
  const [state, setState] = useState(() => ('BarcodeDetector' in window ? 'idle' : 'unsupported'))
  const onCodeRef = useRef(onCode)
  const pausedRef = useRef(paused)
  useEffect(() => {
    onCodeRef.current = onCode
    pausedRef.current = paused
  })

  useEffect(() => {
    if (state !== 'running') return
    let stream
    let timer
    let stopped = false
    const detector = new window.BarcodeDetector({ formats: ['qr_code'] })
    navigator.mediaDevices
      .getUserMedia({ video: { facingMode: 'environment' }, audio: false })
      .then((s) => {
        if (stopped) return s.getTracks().forEach((t) => t.stop())
        stream = s
        video.current.srcObject = s
        return video.current.play()
      })
      .then(() => {
        const tick = async () => {
          if (stopped) return
          if (!pausedRef.current && video.current?.readyState >= 2) {
            try {
              const codes = await detector.detect(video.current)
              if (codes.length) onCodeRef.current(codes[0].rawValue)
            } catch {
              // cuadro ilegible: se intenta con el siguiente
            }
          }
          timer = setTimeout(tick, 250)
        }
        tick()
      })
      .catch(() => setState('denied'))
    return () => {
      stopped = true
      clearTimeout(timer)
      stream?.getTracks().forEach((t) => t.stop())
    }
  }, [state])

  if (state === 'unsupported') {
    return <p className="muted">Este navegador no puede leer QR con la cámara. Usa la captura manual o un lector USB.</p>
  }
  if (state === 'denied') {
    return <p className="field-error">No se pudo usar la cámara. Revisa el permiso del navegador o usa la captura manual.</p>
  }
  return (
    <div className="scanner">
      {state === 'idle' ? (
        <button type="button" className="btn btn-accent btn-block" onClick={() => setState('running')}>
          Activar cámara
        </button>
      ) : (
        <>
          <video ref={video} className="scanner-video" muted playsInline aria-label="Vista de la cámara" />
          <button type="button" className="btn btn-ghost" onClick={() => setState('idle')}>Apagar cámara</button>
        </>
      )}
    </div>
  )
}
