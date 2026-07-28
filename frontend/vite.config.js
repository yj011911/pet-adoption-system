import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/auth': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/pets': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/images': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/users': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/favorites': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/comments': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/posts': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/stats': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/announcements': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/redis': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/sms': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/species': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/notifications': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/appointments': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/ws': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        ws: true
      }
    }
  }
})
