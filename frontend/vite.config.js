import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// During development the React server forwards API calls to Spring Boot.
export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
