import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    // Passes /api requests on to Spring, so the browser sees one website and the login cookie works.
    proxy: { '/api': 'http://localhost:8080' },
  },
})
