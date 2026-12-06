import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import Events from './pages/Events.jsx'
import Landing from './pages/Landing.jsx'
import NotFound from './pages/NotFound.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Landing />} />
        <Route path="eventos" element={<Events />} />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  )
}
