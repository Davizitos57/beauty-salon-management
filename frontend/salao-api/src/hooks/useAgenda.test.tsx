import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useAgenda } from './useAgenda'
import api from '@/services/api'

vi.mock('@/services/api', () => ({ default: { get: vi.fn() } }))

const get = vi.mocked(api.get)

function wrapper({ children }: { children: ReactNode }) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>
}

beforeEach(() => {
  get.mockReset()
  get.mockResolvedValue({ data: { days: [] } })
})

describe('useAgenda', () => {
  it('envia view, date e status repetido sem colchetes', async () => {
    const { result } = renderHook(
      () =>
        useAgenda({
          view: 'WEEKLY',
          date: '2026-11-29',
          statuses: ['CONFIRMED', 'PENDING_CONFIRMATION'],
        }),
      { wrapper },
    )

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    expect(get).toHaveBeenCalledWith('/appointments/agenda', {
      params: {
        view: 'WEEKLY',
        date: '2026-11-29',
        status: ['CONFIRMED', 'PENDING_CONFIRMATION'],
      },
      paramsSerializer: { indexes: null },
    })
  })

  it('sem filtro não envia status', async () => {
    const { result } = renderHook(() => useAgenda({ view: 'DAILY', date: '2026-11-29' }), { wrapper })

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    expect(get.mock.calls[0][1]?.params).toEqual({
      view: 'DAILY',
      date: '2026-11-29',
      status: undefined,
    })
  })
})
