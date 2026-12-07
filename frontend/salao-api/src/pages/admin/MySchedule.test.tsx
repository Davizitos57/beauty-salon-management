import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import MySchedule from './MySchedule'
import api from '@/services/api'

vi.mock('@/services/api', () => ({ default: { get: vi.fn(), put: vi.fn() } }))

const get = vi.mocked(api.get)
const put = vi.mocked(api.put)

const SLOTS = [
  { dayOfWeek: 'TUESDAY', startTime: '08:00:00', endTime: '12:00:00', blocked: false },
]

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <MySchedule />
    </QueryClientProvider>,
  )
}

beforeEach(() => {
  get.mockReset()
  put.mockReset()
  get.mockImplementation(async (url: string) =>
    url === '/csrf' ? { data: { token: 't', headerName: 'X-CSRF-TOKEN' } } : { data: SLOTS },
  )
  put.mockResolvedValue({ data: null })
})

describe('Meu expediente', () => {
  it('edita, adiciona e salva os intervalos', async () => {
    renderPage()

    const end = await screen.findByLabelText('Fim, Terça-feira, intervalo 1')
    await userEvent.clear(end)
    await userEvent.type(end, '11:30')
    await userEvent.click(screen.getByRole('button', { name: 'Adicionar intervalo em Quarta-feira' }))
    await userEvent.click(screen.getByRole('button', { name: 'Salvar expediente' }))

    await waitFor(() =>
      expect(put).toHaveBeenCalledWith(
        '/me/schedule',
        {
          slots: [
            { dayOfWeek: 'TUESDAY', startTime: '08:00', endTime: '11:30', blocked: false },
            { dayOfWeek: 'WEDNESDAY', startTime: '09:00', endTime: '18:00', blocked: false },
          ],
        },
        { headers: { 'X-CSRF-TOKEN': 't' } },
      ),
    )
    expect(await screen.findByRole('status')).toHaveTextContent('Expediente salvo')
  })

  it('remove um intervalo', async () => {
    renderPage()

    await userEvent.click(await screen.findByRole('button', { name: 'Remover intervalo 1 de Terça-feira' }))
    await userEvent.click(screen.getByRole('button', { name: 'Salvar expediente' }))

    await waitFor(() => expect(put).toHaveBeenCalledWith('/me/schedule', { slots: [] }, expect.anything()))
  })

  it('mostra a recusa do backend', async () => {
    put.mockRejectedValue(
      Object.assign(new Error(), {
        isAxiosError: true,
        response: { status: 400, data: { detail: 'Terça-feira: há intervalos sobrepostos' } },
      }),
    )
    renderPage()

    await userEvent.click(await screen.findByRole('button', { name: 'Salvar expediente' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('há intervalos sobrepostos')
  })
})
