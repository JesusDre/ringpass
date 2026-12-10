import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// En desarrollo, /api se reenvía al backend local (en Docker lo hace nginx.conf).
export default defineConfig({
  // Ruta pública de la app (ej. /ringpass-test/ringpass/). La define el Dockerfile desde PUBLIC_PATH.
  base: process.env.VITE_BASE || '/',
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
