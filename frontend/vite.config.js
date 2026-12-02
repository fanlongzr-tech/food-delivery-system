import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// Styles come from the single full Element Plus stylesheet imported in main.js. Keeping the
// resolver from injecting per-component style entries avoids dev-server re-optimization churn.
const elementPlus = ElementPlusResolver({ importStyle: false })

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({
      resolvers: [elementPlus],
      dts: false
    }),
    Components({
      resolvers: [elementPlus],
      dts: false
    })
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: '127.0.0.1',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: 'dist'
  }
})
