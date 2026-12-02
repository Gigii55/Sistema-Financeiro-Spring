import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig({
  plugins: [
    react(),
    VitePWA({
      registerType: 'autoUpdate',
      injectRegister: 'inline',
      includeManifestIcons: false,
      manifest: {
        id: '/',
        name: 'Astrotech',
        short_name: 'Astrotech',
        lang: 'pt-BR',
        description: 'Gestão financeira pessoal e compartilhada.',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        theme_color: '#0f523e',
        background_color: '#f7faf9',
        icons: [
          { src: '/pwa-192.png', sizes: '192x192', type: 'image/png' },
          { src: '/pwa-512.png', sizes: '512x512', type: 'image/png' },
        ],
      },
      workbox: {
        clientsClaim: true,
        skipWaiting: true,
        globPatterns: [
          'index.html',
          'assets/**/*.{js,css,woff,woff2,ttf,eot,png,svg,jpg,jpeg,webp,avif,gif,ico}',
          'pwa-{192,512}.png',
        ],
        navigateFallback: 'index.html',
        navigateFallbackAllowlist: [
          /^\/(?:\?.*)?$/,
          /^\/(?:cadastro|esqueceuSenha|codigo|dashboard|transacoes|categorias|carteiras|perfil|app\/perfil\/senha)\/?(?:\?.*)?$/i,
        ],
      },
    }),
  ],
})
