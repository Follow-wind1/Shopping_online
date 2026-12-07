import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发时把 /api 代理到网关；打包后由部署环境提供同源接口
export default defineConfig({
  // 相对路径：打包产物可被 Capacitor 以 file/localhost 方案直接加载
  base: './',
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/uploads': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true }
    }
  },
  build: { outDir: 'dist', emptyOutDir: true }
})
