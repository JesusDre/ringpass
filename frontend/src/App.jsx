import { lazy, Suspense } from 'react'
import { Route, Routes } from 'react-router-dom'
import RequireAuth from './auth/RequireAuth.jsx'
import { ROLES } from './auth/roles.js'
import Layout from './components/Layout.jsx'
import Spinner from './components/Spinner.jsx'
import EventDetail from './pages/EventDetail.jsx'
import Events from './pages/Events.jsx'
import Landing from './pages/Landing.jsx'
import Login from './pages/Login.jsx'
import NotFound from './pages/NotFound.jsx'
import Register from './pages/Register.jsx'

// Páginas por rol: se descargan solo cuando se visitan (paquete inicial más ligero).
const AdminHome = lazy(() => import('./pages/admin/AdminHome.jsx'))
const Catalogs = lazy(() => import('./pages/admin/Catalogs.jsx'))
const Donations = lazy(() => import('./pages/admin/Donations.jsx'))
const EventsAdmin = lazy(() => import('./pages/admin/EventsAdmin.jsx'))
const Fees = lazy(() => import('./pages/admin/Fees.jsx'))
const Users = lazy(() => import('./pages/admin/Users.jsx'))
const Checkout = lazy(() => import('./pages/fan/Checkout.jsx'))
const MyDonations = lazy(() => import('./pages/fan/MyDonations.jsx'))
const MyTickets = lazy(() => import('./pages/fan/MyTickets.jsx'))
const TicketView = lazy(() => import('./pages/fan/TicketView.jsx'))
const OrganizerHome = lazy(() => import('./pages/organizer/OrganizerHome.jsx'))
const SalesSetup = lazy(() => import('./pages/organizer/SalesSetup.jsx'))
const Staff = lazy(() => import('./pages/organizer/Staff.jsx'))
const StaffHome = lazy(() => import('./pages/staff/StaffHome.jsx'))
const Profile = lazy(() => import('./pages/Profile.jsx'))
const PaymentForm = lazy(() => import('./components/PaymentForm.jsx'))

export default function App() {
  return (
    <Suspense fallback={<Spinner label="Cargando…" />}>
    <Routes>
      <Route element={<Layout />}>
        {/* Públicas */}
        <Route index element={<Landing />} />
        <Route path="eventos" element={<Events />} />
        <Route path="eventos/:eventId" element={<EventDetail />} />
        <Route path="login" element={<Login />} />
        <Route path="registro" element={<Register />} />

        {/* Cualquier rol con sesión */}
        <Route element={<RequireAuth />}>
          <Route path="perfil" element={<Profile />} />
        </Route>

        {/* Por rol */}
        <Route element={<RequireAuth roles={[ROLES.SUPERADMIN]} />}>
          <Route path="admin" element={<AdminHome />} />
          <Route path="admin/catalogos" element={<Catalogs />} />
          <Route path="admin/cargos" element={<Fees />} />
          <Route path="admin/usuarios" element={<Users />} />
          <Route path="admin/funciones" element={<EventsAdmin />} />
          <Route path="admin/donaciones" element={<Donations />} />
        </Route>
        <Route element={<RequireAuth roles={[ROLES.ORGANIZER]} />}>
          <Route path="organizador" element={<OrganizerHome />} />
          <Route path="organizador/taquilleros" element={<Staff />} />
          <Route path="organizador/eventos/:eventId" element={<SalesSetup />} />
        </Route>
        <Route element={<RequireAuth roles={[ROLES.STAFF]} />}>
          <Route path="taquilla" element={<StaffHome />} />
        </Route>
        <Route element={<RequireAuth roles={[ROLES.FAN]} />}>
          <Route path="mis-boletos" element={<MyTickets />} />
          <Route path="mis-donaciones" element={<MyDonations />} />
          <Route path="mis-boletos/:ticketId" element={<TicketView />} />
          <Route path="compra/:holdId" element={<Checkout PaymentForm={PaymentForm} />} />
        </Route>

        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
    </Suspense>
  )
}
