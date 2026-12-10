import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

const backend = process.env.VITE_DEV_PROXY_TARGET || 'http://localhost:8080'
const proxy = {
  '/api': { target: backend, changeOrigin: false },
  '/uploads': { target: backend, changeOrigin: false }
}

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy
  },
  preview: { proxy }
})
