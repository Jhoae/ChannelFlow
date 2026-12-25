import { defineConfig } from 'vite'

export default defineConfig({
  appType: 'mpa',
  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    cors: false,
    proxy: {
      '^/api/': { target: 'http://127.0.0.1:18080' },
    },
  },
})
