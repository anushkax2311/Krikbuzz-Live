/// <reference types="node" />
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { readFileSync } from 'node:fs'
import { defineConfig, loadEnv, type Plugin } from 'vite'

/** Build only: adds a strict Content-Security-Policy and writes the service worker. */
function secureOffline(api: string): Plugin {
  const origin = api ? new URL(api).origin : ''
  const connect = ["'self'", origin, origin.replace(/^http/, 'ws')].filter(Boolean).join(' ')
  const policy = [
    "default-src 'self'", "script-src 'self'",
    "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com", "font-src https://fonts.gstatic.com",
    "img-src 'self' data:", `connect-src ${connect}`, "worker-src 'self'", "manifest-src 'self'",
    "object-src 'none'", "base-uri 'self'", "form-action 'self'",
  ].join('; ')
  return {
    name: 'secure-offline',
    apply: 'build',
    transformIndexHtml: () => [{ tag: 'meta', attrs: { 'http-equiv': 'Content-Security-Policy', content: policy }, injectTo: 'head-prepend' }],
    generateBundle(_, bundle) {
      const shell = ['/index.html', '/manifest.webmanifest', '/icon-192.png',
        ...Object.keys(bundle).filter((f) => f.startsWith('assets/')).map((f) => `/${f}`)]
      const source = readFileSync('sw.template.js', 'utf8')
        .replace('__VERSION__', String(Date.now()))
        .replace('__SHELL__', JSON.stringify(shell))
        .replace('__API__', api.replace(/\/$/, ''))
      this.emitFile({ type: 'asset', fileName: 'sw.js', source })
    },
  }
}

// In development the API is proxied, so the browser sees one origin and no CORS setup is needed.
export default defineConfig(({ mode }) => ({
  plugins: [react(), tailwindcss(), secureOffline(loadEnv(mode, '.', 'VITE_').VITE_API_BASE_URL ?? '')],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/ws': { target: 'ws://localhost:8080', ws: true },
    },
  },
}))
