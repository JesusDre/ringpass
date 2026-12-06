import QRCode from 'qrcode'
import { useEffect, useState } from 'react'

/** QR generado en el navegador (sin servicios externos), con margen y alto contraste para escanear. */
export default function QrCode({ value, size = 240, label }) {
  const [src, setSrc] = useState(null)
  useEffect(() => {
    let active = true
    QRCode.toDataURL(value, { width: size * 2, margin: 2, errorCorrectionLevel: 'M', color: { dark: '#000000', light: '#ffffff' } })
      .then((url) => active && setSrc(url))
    return () => {
      active = false
    }
  }, [value, size])
  if (!src) return <div className="qr-placeholder" style={{ width: size, height: size }} />
  return <img src={src} width={size} height={size} alt={label} className="qr" />
}
