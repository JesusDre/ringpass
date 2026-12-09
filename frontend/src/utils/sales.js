/** Estado de la venta de un evento: etiqueta y estilo de la insignia. */
export const SALES_STATUS = {
  DRAFT: { label: 'Por configurar', className: 'badge-warn' },
  ON_SALE: { label: 'A la venta', className: 'badge-success' },
  PAUSED: { label: 'Venta pausada', className: '' },
  CLOSED: { label: 'Venta cerrada', className: '' },
  CANCELLED: { label: 'Cancelado en RingMatch', className: 'badge-danger' },
}

/** Estado de un boleto. */
export const TICKET_STATUS = {
  VALID: { label: 'Válido', className: 'badge-success' },
  USED: { label: 'Usado', className: '' },
  CANCELLED: { label: 'Cancelado', className: 'badge-danger' },
}
