import { Route, Routes } from 'react-router-dom'
import RequireAuth from './auth/RequireAuth.jsx'
import { ROLES } from './auth/roles.js'
import Layout from './components/Layout.jsx'
import AdminHome from './pages/admin/AdminHome.jsx'
import Catalogs from './pages/admin/Catalogs.jsx'
import Donations from './pages/admin/Donations.jsx'
import EventsAdmin from './pages/admin/EventsAdmin.jsx'
import Fees from './pages/admin/Fees.jsx'
import Users from './pages/admin/Users.jsx'
import EventDetail from './pages/EventDetail.jsx'
import Events from './pages/Events.jsx'
import PaymentForm from './components/PaymentForm.jsx'
import Checkout from './pages/fan/Checkout.jsx'
import MyDonations from './pages/fan/MyDonations.jsx'
import MyTickets from './pages/fan/MyTickets.jsx'
import TicketView from './pages/fan/TicketView.jsx'
import Landing from './pages/Landing.jsx'
import Login from './pages/Login.jsx'
import NotFound from './pages/NotFound.jsx'
import OrganizerHome from './pages/organizer/OrganizerHome.jsx'
import SalesSetup from './pages/organizer/SalesSetup.jsx'
import Staff from './pages/organizer/Staff.jsx'
import Profile from './pages/Profile.jsx'
import Register from './pages/Register.jsx'
import StaffHome from './pages/staff/StaffHome.jsx'

export default function App() {
  return (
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
  )
}
