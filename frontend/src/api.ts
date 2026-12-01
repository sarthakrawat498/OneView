import type { DashboardResponse, ServicesResponse } from './types'

async function request<T>(url: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(url, { signal, headers: { Accept: 'application/json' } })
  if (!response.ok) {
    const body = await response.json().catch(() => null)
    throw new Error(body?.detail ?? `Request failed with status ${response.status}`)
  }
  const payload: unknown = await response.json()
  return normalizeKeys(payload) as T
}

// Keep the UI resilient if the API serializer emits snake_case for record
// components while the client models use camelCase.
function normalizeKeys(value: unknown): unknown {
  if (Array.isArray(value)) return value.map(normalizeKeys)
  if (value === null || typeof value !== 'object') return value

  return Object.fromEntries(
    Object.entries(value).map(([key, item]) => [
      key.replace(/_([a-z])/g, (_, letter: string) => letter.toUpperCase()),
      normalizeKeys(item),
    ]),
  )
}

export function getServices(signal?: AbortSignal) {
  return request<ServicesResponse>('/api/v1/services', signal)
}

export function getDashboard(
  from: string,
  to: string,
  service: string,
  signal?: AbortSignal,
) {
  const params = new URLSearchParams({ from, to })
  if (service) params.set('service', service)
  return request<DashboardResponse>(`/api/v1/dashboard?${params.toString()}`, signal)
}

