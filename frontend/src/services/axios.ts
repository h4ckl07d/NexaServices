import axios, { type InternalAxiosRequestConfig } from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api/v1',
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

const unsafeMethods = new Set(['post', 'put', 'patch', 'delete'])
let csrfBootstrap: Promise<void> | undefined

function readCookie(name: string): string | undefined {
  const prefix = `${name}=`
  const entry = document.cookie.split(';').map((part) => part.trim()).find((part) => part.startsWith(prefix))
  if (!entry) return undefined

  try {
    return decodeURIComponent(entry.slice(prefix.length))
  } catch {
    return entry.slice(prefix.length)
  }
}

async function ensureCsrfCookie(): Promise<string | undefined> {
  let token = readCookie('XSRF-TOKEN')
  if (!token) {
    csrfBootstrap ??= api.get('/health').then(() => undefined).finally(() => {
      csrfBootstrap = undefined
    })
    await csrfBootstrap
    token = readCookie('XSRF-TOKEN')
  }
  return token
}

api.interceptors.request.use(async (config: InternalAxiosRequestConfig) => {
  if (unsafeMethods.has((config.method ?? 'get').toLowerCase())) {
    const token = await ensureCsrfCookie()
    if (token) config.headers.set('X-XSRF-TOKEN', token)
  }
  // Let the browser set the multipart boundary; the instance default is application/json.
  if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
    config.headers.delete('Content-Type')
  }
  return config
})

export { ensureCsrfCookie }
export default api
