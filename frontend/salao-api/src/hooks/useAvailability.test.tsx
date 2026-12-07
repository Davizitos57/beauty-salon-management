import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useAvailability } from './useAvailability'
import { useRescheduleAvailability } from './useRescheduleAvailability'
import api from '@/services/api'

vi.mock('@/services/api', () => ({ default: { get: vi.fn() } }))

const get = vi.mocked(api.get)

const wrapper = ({ children }: { children: ReactNode }) => (
  <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
    {children}
  </QueryClientProvider>
)

beforeEach(() => {
  get.mockReset()
  get.mockResolvedValue({ data: { availableTimes: ['09:00:00'] } })
})

describe('useAvailability', () => {
  it('com um serviço usa o parâmetro serviceId (e o profissional)', async () => {
    const { result } = renderHook(() => useAvailability('s1', '2026-12-01', 'p1'), { wrapper })

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    expect(get).toHaveBeenCalledWith(
      '/appointments/availability',
      expect.objectContaining({ params: { serviceId: 's1', date: '2026-12-01', professionalId: 'p1' } }),
    )
  })

  it('com vários serviços envia serviceIds repetidos, sem profissional', async () => {
    const { result } = renderHook(() => useAvailability(['s1', 's2'], '2026-12-01', 'p1'), { wrapper })

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    const [url, config] = get.mock.calls[0]
    expect(url).toBe('/appointments/availability')
    expect(config).toMatchObject({
      params: { serviceIds: ['s1', 's2'], date: '2026-12-01' },
      paramsSerializer: { indexes: null },
    })
  })

  it('não consulta sem serviço ou sem data', () => {
    renderHook(() => useAvailability([], '2026-12-01'), { wrapper })
    renderHook(() => useAvailability(['s1'], ''), { wrapper })
    expect(get).not.toHaveBeenCalled()
  })
})

describe('useRescheduleAvailability', () => {
  it('consulta os horários do agendamento inteiro no dia', async () => {
    const { result } = renderHook(() => useRescheduleAvailability('a1', '2026-12-02'), { wrapper })

    await waitFor(() => expect(result.current.isSuccess).toBe(true))
    expect(get).toHaveBeenCalledWith('/appointments/a1/reschedule-availability', {
      params: { date: '2026-12-02' },
    })
  })

  it('não consulta sem data', () => {
    renderHook(() => useRescheduleAvailability('a1', ''), { wrapper })
    expect(get).not.toHaveBeenCalled()
  })
})
