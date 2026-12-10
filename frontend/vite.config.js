import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// En desarrollo, /api se reenvía al backend local (en Docker lo hace nginx.conf).
export default defineConfig({
  // Ruta donde vive la app detrás del proxy (/ringpass/ o /ringpass-test/). La define el Jenkinsfile.
  base: process.env.VITE_BASE || '/',
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
