const configuredApiUrl = import.meta.env.VITE_API_URL?.trim()

export const API_BASE = configuredApiUrl
    ? configuredApiUrl.replace(/\/+$/, '')
    : ''

export function apiUrl(path) {
    return `${API_BASE}${path.startsWith('/') ? path : `/${path}`}`
}

export function websocketUrl() {
    const base = API_BASE || window.location.origin
    const url = new URL('/ws', base)
    url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
    return url.toString()
}
