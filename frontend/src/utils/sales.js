/** Estado de la venta de un evento: etiqueta y estilo de la insignia. */
export const SALES_STATUS = {
  DRAFT: { label: 'Por configurar', className: 'badge-warn' },
  ON_SALE: { label: 'A la venta', className: 'badge-success' },
  PAUSED: { label: 'Venta pausada', className: '' },
  CLOSED: { label: 'Venta cerrada', className: '' },
  CANCELLED: { label: 'Cancelado en RingMatch', className: 'badge-danger' },
}
