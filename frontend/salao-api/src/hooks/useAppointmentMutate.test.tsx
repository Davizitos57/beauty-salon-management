import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useAppointmentMutate } from './useAppointmentMutate'
import { useAppointmentReschedule } from './useAppointmentReschedule'
import api from '@/services/api'

vi.mock('@/services/api', () => ({ default: { post: vi.fn(), patch: vi.fn() } }))

const post = vi.mocked(api.post)
const patch = vi.mocked(api.patch)

function setup() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const invalidate = vi.spyOn(client, 'invalidateQueries')
  const wrapper = ({ children }: { children: ReactNode }) => (
    <QueryClientProvider client={client}>{children}</QueryClientProvider>
  )
  return { wrapper, invalidate }
}

const invalidatedKeys = (spy: ReturnType<typeof setup>['invalidate']) =>
  spy.mock.calls.map(([filters]) => (filters as { queryKey: string[] }).queryKey[0])

beforeEach(() => {
  post.mockReset()
  patch.mockReset()
})

describe('useAppointmentMutate', () => {
  it('faz POST /appointments e invalida agenda, dashboard e disponibilidade', async () => {
    post.mockResolvedValue({ data: { id: 'a1' } })
    const { wrapper, invalidate } = setup()
    const { result } = renderHook(() => useAppointmentMutate(), { wrapper })

    const body = {
      client: { name: 'Ana', cellphoneNumber: '31999990000', email: '' },
      items: [{ serviceId: 's1', date: '2026-12-01', startTime: '09:00' }],
    }
    result.current.mutate(body)

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    expect(post).toHaveBeenCalledWith('/appointments', body)
    expect(invalidatedKeys(invalidate)).toEqual(
      expect.arrayContaining(['agenda', 'dashboard-data', 'availability-data']),
    )
  })
})

describe('useAppointmentReschedule', () => {
  it('faz PATCH /appointments/{id}/reschedule sem o id no corpo e invalida as consultas', async () => {
    patch.mockResolvedValue({ data: { id: 'a1' } })
    const { wrapper, invalidate } = setup()
    const { result } = renderHook(() => useAppointmentReschedule(), { wrapper })

    result.current.mutate({ id: 'a1', date: '2026-12-02', startTime: '14:00', reason: 'Imprevisto' })

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    expect(patch).toHaveBeenCalledWith('/appointments/a1/reschedule', {
      date: '2026-12-02',
      startTime: '14:00',
      reason: 'Imprevisto',
    })
    expect(invalidatedKeys(invalidate)).toEqual(
      expect.arrayContaining(['agenda', 'dashboard-data', 'availability-data']),
    )
  })
})
