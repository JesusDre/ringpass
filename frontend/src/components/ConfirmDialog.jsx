import Modal from './Modal.jsx'

/** Confirmación antes de una acción irreversible. */
export default function ConfirmDialog({ open, title, children, confirmLabel = 'Eliminar', busy, onConfirm, onCancel }) {
  return (
    <Modal
      open={open}
      title={title}
      onClose={onCancel}
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onCancel} disabled={busy}>
            Cancelar
          </button>
          <button type="button" className="btn btn-danger" onClick={onConfirm} disabled={busy}>
            {busy ? 'Eliminando…' : confirmLabel}
          </button>
        </>
      }
    >
      <p>{children}</p>
    </Modal>
  )
}
