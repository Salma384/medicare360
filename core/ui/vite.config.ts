import {defineConfig} from 'vite'
import tailwind from '@tailwindcss/vite'

export default defineConfig({
  plugins:[tailwind()],
  build:{
    lib:{entry:'main.tsx',formats:['es'],fileName:()=> 'workspace.js',cssFileName:'workspace'},
    rollupOptions:{output:{chunkFileNames:'[name]-[hash].js'}}
  },
  define:{'process.env.NODE_ENV':JSON.stringify('production')}
})
