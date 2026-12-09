import { z } from 'zod'
import { makeCatalogApi } from '../../api/catalogs.js'

// Reglas iguales a CatalogDtos.java del backend.
const text = (label, max, required = true) => {
  const base = z.string().trim().max(max, `Máximo ${max} caracteres`)
  return required ? base.min(1, label) : base
}
const int = (msg, min, max, minMsg, maxMsg) =>
  z.coerce.number({ error: msg }).int(msg).min(min, minMsg).max(max, maxMsg)
const emptyToNull = (s) => (s && s.trim() ? s.trim() : null)
const fmt = new Intl.NumberFormat('es-MX')

export const venuesConfig = {
  key: 'recintos',
  tab: 'Recintos',
  singular: 'recinto',
  plural: 'recintos',
  api: makeCatalogApi('/admin/venues'),
  rowLabel: (r) => r.name,
  columns: [
    { key: 'name', label: 'Nombre' },
    { key: 'place', label: 'Ubicación', render: (r) => `${r.city}, ${r.state}` },
    { key: 'address', label: 'Dirección', className: 'hide-md' },
    { key: 'maxCapacity', label: 'Aforo', className: 'num', render: (r) => fmt.format(r.maxCapacity) },
  ],
  fields: [
    { name: 'name', label: 'Nombre', wide: true, autoFocus: true },
    { name: 'address', label: 'Dirección', wide: true },
    { name: 'city', label: 'Municipio o ciudad' },
    { name: 'state', label: 'Estado' },
    { name: 'maxCapacity', label: 'Aforo máximo', type: 'number', inputMode: 'numeric', hint: 'Personas que caben en total' },
  ],
  schema: z.object({
    name: text('Escribe el nombre del recinto', 120),
    address: text('Escribe la dirección', 200),
    city: text('Escribe el municipio o ciudad', 100),
    state: text('Escribe el estado', 60),
    maxCapacity: int('Escribe el aforo máximo', 1, 100000, 'El aforo debe ser al menos 1', 'El aforo no puede pasar de 100,000'),
  }),
  toForm: (r) => ({
    name: r?.name ?? '',
    address: r?.address ?? '',
    city: r?.city ?? '',
    state: r?.state ?? 'Morelos',
    maxCapacity: r?.maxCapacity ?? '',
  }),
  toRequest: (v) => v,
}

export const zoneTypesConfig = {
  key: 'zonas',
  tab: 'Tipos de zona',
  singular: 'tipo de zona',
  plural: 'tipos de zona',
  api: makeCatalogApi('/admin/zone-types'),
  rowLabel: (r) => r.name,
  columns: [
    { key: 'sortOrder', label: 'Orden', className: 'num' },
    { key: 'name', label: 'Nombre' },
    { key: 'description', label: 'Descripción', render: (r) => r.description ?? '—' },
  ],
  fields: [
    { name: 'name', label: 'Nombre', autoFocus: true },
    { name: 'sortOrder', label: 'Orden', type: 'number', inputMode: 'numeric', hint: '1 = la más cercana al ring' },
    { name: 'description', label: 'Descripción (opcional)', as: 'textarea', rows: 3, wide: true },
  ],
  schema: z.object({
    name: text('Escribe el nombre de la zona', 60),
    sortOrder: int('Escribe el orden', 1, 99, 'El orden empieza en 1', 'El orden máximo es 99'),
    description: text('', 255, false),
  }),
  toForm: (r) => ({ name: r?.name ?? '', sortOrder: r?.sortOrder ?? '', description: r?.description ?? '' }),
  toRequest: (v) => ({ ...v, description: emptyToNull(v.description) }),
}

export const paymentMethodsConfig = {
  key: 'pagos',
  tab: 'Métodos de pago',
  singular: 'método de pago',
  plural: 'métodos de pago',
  api: makeCatalogApi('/admin/payment-methods'),
  rowLabel: (r) => r.name,
  columns: [
    { key: 'name', label: 'Nombre' },
    { key: 'code', label: 'Código', render: (r) => <code>{r.code}</code> },
    { key: 'description', label: 'Descripción', className: 'hide-md', render: (r) => r.description ?? '—' },
  ],
  fields: [
    {
      name: 'code',
      label: 'Código',
      autoFocus: true,
      readOnlyOnEdit: true,
      hint: 'Mayúsculas, números y _ . No se puede cambiar después.',
    },
    { name: 'name', label: 'Nombre' },
    { name: 'description', label: 'Descripción (opcional)', as: 'textarea', rows: 3, wide: true },
  ],
  schema: z.object({
    code: z
      .string()
      .trim()
      .regex(/^[A-Z][A-Z0-9_]{2,29}$/, 'Usa de 3 a 30 mayúsculas, números o guion bajo (ej. CARD_SANDBOX)')
      .optional(),
    name: text('Escribe el nombre', 80),
    description: text('', 255, false),
  }),
  toForm: (r) => ({ code: r?.code ?? '', name: r?.name ?? '', description: r?.description ?? '' }),
  toRequest: (v) => ({ ...v, description: emptyToNull(v.description) }),
}

export const CATALOGS = [venuesConfig, zoneTypesConfig, paymentMethodsConfig]
