/** Roles de RingPass: etiqueta, página de inicio y menú de cada uno. */
export const ROLES = {
  SUPERADMIN: 'SUPERADMIN',
  ORGANIZER: 'ORGANIZER',
  STAFF: 'STAFF',
  FAN: 'FAN',
}

export const ROLE_LABEL = {
  SUPERADMIN: 'SuperAdmin',
  ORGANIZER: 'Organizador',
  STAFF: 'Taquilla',
  FAN: 'Aficionado',
}

/** A dónde llega cada rol al iniciar sesión. */
export const ROLE_HOME = {
  SUPERADMIN: '/admin',
  ORGANIZER: '/organizador',
  STAFF: '/taquilla',
  FAN: '/eventos',
}

/** Enlaces de la barra según el rol (además de "Eventos", que es público). */
export const ROLE_NAV = {
  SUPERADMIN: [
    { to: '/admin', label: 'Panel', end: true },
    { to: '/admin/funciones', label: 'Funciones' },
    { to: '/admin/usuarios', label: 'Usuarios' },
    { to: '/admin/donaciones', label: 'Donaciones' },
    { to: '/admin/catalogos', label: 'Catálogos' },
  ],
  ORGANIZER: [
    { to: '/organizador', label: 'Mis eventos', end: true },
    { to: '/organizador/taquilleros', label: 'Taquilleros' },
  ],
  STAFF: [{ to: '/taquilla', label: 'Taquilla' }],
  FAN: [
    { to: '/mis-boletos', label: 'Mis boletos' },
    { to: '/mis-donaciones', label: 'Mis donaciones' },
  ],
}

/** Secciones exclusivas de un rol (las mismas que protege App.jsx). */
const ROLE_SECTIONS = [
  { prefix: '/admin', role: 'SUPERADMIN' },
  { prefix: '/organizador', role: 'ORGANIZER' },
  { prefix: '/taquilla', role: 'STAFF' },
  { prefix: '/mis-boletos', role: 'FAN' },
  { prefix: '/compra', role: 'FAN' },
  { prefix: '/mis-donaciones', role: 'FAN' },
]

/** ¿Este rol puede abrir esta ruta? Las rutas no listadas son de cualquier rol. */
export function canAccess(path, role) {
  const section = ROLE_SECTIONS.find((s) => path === s.prefix || path.startsWith(`${s.prefix}/`))
  return !section || section.role === role
}

/** A dónde ir tras iniciar sesión: la página pedida si es de su rol; si no, su inicio. */
export function landingFor(user, from) {
  if (user.mustChangePassword) return '/perfil'
  return from && canAccess(from.split('?')[0], user.role) ? from : ROLE_HOME[user.role]
}
