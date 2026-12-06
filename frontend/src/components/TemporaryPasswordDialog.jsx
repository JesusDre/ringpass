import { useState } from 'react'
import Modal from './Modal.jsx'

/** Muestra UNA sola vez la contraseña temporal de una cuenta recién creada. */
export default function TemporaryPasswordDialog({ result, onClose }) {
  const [copied, setCopied] = useState(false)
  if (!result) return null
  const { account, temporaryPassword } = result

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(temporaryPassword)
      setCopied(true)
    } catch {
      setCopied(false)
    }
  }

  return (
    <Modal
      open
      title="Cuenta creada"
      onClose={onClose}
      footer={
        <button type="button" className="btn btn-primary" onClick={onClose}>
          Ya la guardé
        </button>
      }
    >
      <p>
        Comparte estos datos con <strong>{account.fullName}</strong>. Al entrar por primera vez se le pedirá
        cambiar la contraseña.
      </p>
      <dl className="credentials">
        <dt>Correo</dt>
        <dd>{account.email}</dd>
        <dt>Contraseña temporal</dt>
        <dd>
          <code className="temp-password">{temporaryPassword}</code>
          <button type="button" className="btn btn-ghost btn-sm" onClick={copy}>
            {copied ? '¡Copiada!' : 'Copiar'}
          </button>
        </dd>
      </dl>
      <p className="warning" role="note">
        Esta es la única vez que se muestra. Si se pierde, habrá que crear la cuenta de nuevo.
      </p>
    </Modal>
  )
}
