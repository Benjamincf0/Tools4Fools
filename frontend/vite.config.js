import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// Backend calls use /api/..., which is removed before forwarding to Spring Boot.
const backendProxy = {
  '/api': {
    target: process.env.DEMO_BACKEND_URL || 'http://localhost:8080',
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/api/, ''),
  },
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  server: {
    proxy: backendProxy,
    allowedHosts: process.env.VITE_DEMO_RUN_ID ? ['localhost.'] : [],
  },
  preview: {
    proxy: backendProxy,
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
})
