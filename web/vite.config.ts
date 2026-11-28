import fs from 'node:fs'
import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { searchForWorkspaceRoot, type Plugin } from 'vite'
import { defineConfig } from 'vitest/config'

const sqliteWorkerSpecifier = 'bibleplanner-sqlite-worker/worker.js'
const sqliteWorkerDirectory = path.resolve(import.meta.dirname, '../core/provider/room/web-worker')
const sharedLibraryDirectory = path.resolve(import.meta.dirname, '../shared/build/dist/js/productionLibrary')

/*
 * Why: :core:provider:room starts its SQLite worker with new URL("bibleplanner-sqlite-worker/worker.js",
 * import.meta.url), a package webpack resolves for the Compose web app. Vite reads that URL as a file next to the
 * library, which isn't there (the library's package.json leaves local npm packages out), so this points it at the
 * worker's source in the module.
 */
function sqliteWorker(): Plugin {
  const worker = path.join(sqliteWorkerDirectory, 'worker.js')
  // Why: Vite asks for the worker as worker.js?worker_file&type=module, a query it still needs, so it is kept.
  const redirect = (id: string): string | null => {
    const queryStart = id.indexOf('?')
    const file = queryStart === -1 ? id : id.slice(0, queryStart)
    const query = queryStart === -1 ? '' : id.slice(queryStart)
    return file.endsWith(sqliteWorkerSpecifier) ? worker + query : null
  }
  return {
    name: 'bibleplanner-sqlite-worker',
    // The production build resolves the worker entry through the plugins.
    resolveId: redirect,
    // The dev server rewrites the URL to /@fs/<library>/bibleplanner-sqlite-worker/worker.js and serves it as a file,
    // without asking the plugins, so the request is pointed at the worker's source before Vite looks it up.
    configureServer(server) {
      server.middlewares.use((request, _response, next) => {
        const target = request.url === undefined ? null : redirect(request.url)
        if (target !== null) request.url = `/@fs${target}`
        next()
      })
    },
  }
}

const composeResourcesFolder = 'composeResources'
const composeResourcesDirectory = path.join(sharedLibraryDirectory, composeResourcesFolder)

const composeResourceTypes: Record<string, string> = {
  '.cvr': 'text/plain; charset=utf-8',
  '.json': 'application/json',
  '.xml': 'application/xml',
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.svg': 'image/svg+xml',
  '.ttf': 'font/ttf',
  '.otf': 'font/otf',
}

/*
 * Why: the shared library reads its Compose resources (the reading plans' JSON files, the strings such as the book
 * names) with fetch("./composeResources/..."), which webpack copies for the Compose web app. The library build puts
 * them next to it, so this serves that folder in dev and copies it into the build.
 */
function composeResources(): Plugin {
  return {
    name: 'bibleplanner-compose-resources',
    configureServer(server) {
      server.middlewares.use((request, response, next) => {
        const url = request.url?.split('?')[0]
        if (url?.startsWith(`/${composeResourcesFolder}/`) !== true) {
          next()
          return
        }
        let file: string
        try {
          file = path.resolve(sharedLibraryDirectory, `.${decodeURIComponent(url)}`)
        } catch {
          next()
          return
        }
        // Why: a ../ in the URL must not reach files outside the resources folder, and a folder can't be streamed.
        if (
          !file.startsWith(composeResourcesDirectory + path.sep) ||
          fs.statSync(file, { throwIfNoEntry: false })?.isFile() !== true
        ) {
          next()
          return
        }
        response.setHeader('Content-Type', composeResourceTypes[path.extname(file)] ?? 'application/octet-stream')
        fs.createReadStream(file)
          .on('error', (error) => {
            next(error)
          })
          .pipe(response)
      })
    },
    writeBundle(options) {
      if (options.dir === undefined || !fs.existsSync(composeResourcesDirectory)) return
      fs.cpSync(composeResourcesDirectory, path.join(options.dir, composeResourcesFolder), { recursive: true })
    },
  }
}

export default defineConfig({
  plugins: [react(), tailwindcss(), sqliteWorker(), composeResources()],
  resolve: {
    alias: {
      '@': path.resolve(import.meta.dirname, './src'),
      ws: path.resolve(import.meta.dirname, './src/bridge/ws-browser.ts'),
    },
    // Why: the shared library and the worker live outside web/, so their imports resolve from web/node_modules.
    dedupe: ['@js-joda/core', '@sqlite.org/sqlite-wasm'],
  },
  // Why: both resolve files next to themselves with import.meta.url (the worker, SQLite's wasm), which pre-bundling
  // would move.
  optimizeDeps: {
    exclude: ['bibleplanner-shared', '@sqlite.org/sqlite-wasm'],
  },
  // Why: the dev server only serves files under web/ by default, and the library and the worker live outside it.
  server: {
    fs: {
      allow: [searchForWorkspaceRoot(process.cwd()), sharedLibraryDirectory, sqliteWorkerDirectory],
    },
  },
  worker: {
    format: 'es',
    plugins: () => [sqliteWorker()],
  },
  test: {
    environment: 'jsdom',
    // Why: the hooks and components are tested with fakes; the Kotlin library is exercised by the app itself.
    include: ['src/**/*.test.{ts,tsx}'],
    setupFiles: ['./src/test/setup.ts'],
  },
})
