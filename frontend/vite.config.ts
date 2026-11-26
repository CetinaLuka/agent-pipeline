import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const proxy = {
  '/api': {
    target: 'http://localhost:8000',
    changeOrigin: false,
  },
};

export default defineConfig({
  plugins: [react()],
  server: { port: 8001, strictPort: true, proxy },
  preview: { port: 8001, strictPort: true, proxy },
});
