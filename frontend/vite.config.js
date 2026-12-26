import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  // Le fichier .env est à la racine du projet ; seules les variables VITE_ sont lues par le frontend
  envDir: '..',
  // Port imposé : le backend n'autorise que cette origine (CORS)
  server: { port: 5173, strictPort: true },
})
