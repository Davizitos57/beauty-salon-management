import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AxiosError, type AxiosResponse } from 'axios'
import AppointmentAction from './AppointmentAction'
import { fetchActionPreview, executeAction } from '@/services/appointmentActionApi'
import type { AppointmentActionPreview } from '@/interfaces/AppointmentAction'

vi.mock('@/services/appointmentActionApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/services/appointmentActionApi')>()),
  fetchActionPreview: vi.fn(),
  executeAction: vi.fn(),
}))

const makeError = (response?: unknown) =>
  new AxiosError('msg', undefined, undefined, undefined, response as AxiosResponse)

const preview: AppointmentActionPreview = {
  action: 'CONFIRM',
  allowed: true,
  status: 'SCHEDULED',
  reservationCode: 'AGD-7K2M9P',
  clientName: 'Maria',
  serviceName: 'Corte feminino',
  professionalName: 'Ana',
  date: '2026-11-27',
  startTime: '14:30:00',
  endTime: '15:30:00',
  expiresAt: '2026-11-27T02:30:00Z',
}

function renderPage(token: string | null = 'tok') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <AppointmentAction token={token} />
    </QueryClientProvider>,
  )
}

describe('AppointmentAction', () => {
  beforeEach(() => vi.clearAllMocks())

  it('token nulo mostra Link inválido sem chamar a API', () => {
    renderPage(null)
    expect(screen.getByText('Link inválido')).toBeInTheDocument()
    expect(fetchActionPreview).not.toHaveBeenCalled()
  })

  it('abre o modal automaticamente sem executar a ação', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    renderPage()
    const dialog = await screen.findByRole('dialog', { name: 'Confirmar presença?' })
    expect(within(dialog).getByText('Corte feminino')).toBeInTheDocument()
    expect(within(dialog).getByText(/14:30/)).toBeInTheDocument()
    expect(executeAction).not.toHaveBeenCalled()
  })

  it('agendamento reagendado permite confirmar e avisa que o horário mudou', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue({ ...preview, status: 'RESCHEDULED' })
    renderPage()

    const dialog = await screen.findByRole('dialog', { name: 'Confirmar presença?' })
    expect(within(dialog).getByRole('button', { name: 'Sim, confirmar presença' })).toBeEnabled()
    expect(screen.getByText(/O salão alterou o horário do seu atendimento/)).toBeInTheDocument()
  })

  it('link antigo (410 STALE) orienta a usar o e-mail de alteração de horário', async () => {
    vi.mocked(fetchActionPreview).mockRejectedValue(
      makeError({
        status: 410,
        data: { code: 'STALE', detail: 'Este link não é mais válido porque o agendamento foi alterado.' },
      }),
    )
    renderPage()

    expect(await screen.findByText('Link desatualizado')).toBeInTheDocument()
    expect(screen.getByText(/use os botões dele/)).toBeInTheDocument()
  })

  it('confirmar executa a ação uma vez e mostra sucesso', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    vi.mocked(executeAction).mockResolvedValue({
      action: 'CONFIRM',
      status: 'CONFIRMED',
      reservationCode: 'AGD-7K2M9P',
    })
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Sim, confirmar presença' }))
    expect(await screen.findByText('Presença confirmada!')).toBeInTheDocument()
    expect(executeAction).toHaveBeenCalledTimes(1)
    expect(vi.mocked(executeAction).mock.calls[0][0]).toBe('tok')
    expect(screen.getByRole('link', { name: 'Ir para o site' })).toHaveAttribute('href', '/')
  })

  it('duplo clique dispara a ação só uma vez', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    vi.mocked(executeAction).mockReturnValue(new Promise(() => {}))
    renderPage()
    const btn = await screen.findByRole('button', { name: 'Sim, confirmar presença' })
    await userEvent.dblClick(btn)
    expect(executeAction).toHaveBeenCalledTimes(1)
    expect(btn).toBeDisabled()
  })

  it('erro 410 do POST mostra Link expirado e não sucesso', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    vi.mocked(executeAction).mockRejectedValue(
      makeError({ status: 410, data: { code: 'EXPIRED', detail: 'Este link expirou.' } }),
    )
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Sim, confirmar presença' }))
    expect(await screen.findByText('Link expirado')).toBeInTheDocument()
    expect(screen.getByText('Este link expirou.')).toBeInTheDocument()
    expect(screen.queryByText('Presença confirmada!')).not.toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('erro 409 do POST mostra Ação não permitida', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    vi.mocked(executeAction).mockRejectedValue(
      makeError({
        status: 409,
        data: { code: 'ACTION_NOT_ALLOWED', detail: 'Este agendamento está com status CONFIRMADO...' },
      }),
    )
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Sim, confirmar presença' }))
    expect(await screen.findByText('Ação não permitida')).toBeInTheDocument()
  })

  it('allowed=false mostra informativo sem modal', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue({
      ...preview,
      action: 'CANCEL',
      allowed: false,
      status: 'DENIED',
    })
    renderPage()
    expect(await screen.findByText('Não é possível cancelar este agendamento')).toBeInTheDocument()
    expect(screen.getByText('Este agendamento está com status Cancelado.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('fechar o modal mantém a página e o botão reabre', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Voltar' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar presença' }))
    expect(await screen.findByRole('dialog')).toBeInTheDocument()
  })

  it('erro 400 no preview mostra Link inválido', async () => {
    vi.mocked(fetchActionPreview).mockRejectedValue(
      makeError({ status: 400, data: { code: 'BAD_SIGNATURE', detail: 'Link inválido.' } }),
    )
    renderPage()
    expect(await screen.findByText('Link inválido')).toBeInTheDocument()
  })
  it('erro de rede no POST mostra Tentar novamente e reabre o modal', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    vi.mocked(executeAction).mockRejectedValueOnce(makeError())
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Sim, confirmar presença' }))
    expect(await screen.findByText('Não foi possível conectar')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }))
    expect(await screen.findByRole('dialog', { name: 'Confirmar presença?' })).toBeInTheDocument()
  })

  it('erro de rede no preview: Tentar novamente refaz a consulta', async () => {
    vi.mocked(fetchActionPreview).mockRejectedValueOnce(makeError()).mockResolvedValue(preview)
    renderPage()
    expect(await screen.findByText('Não foi possível conectar')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }))
    expect(await screen.findByRole('dialog', { name: 'Confirmar presença?' })).toBeInTheDocument()
  })

  it('erro EXPIRED não mostra Tentar novamente', async () => {
    vi.mocked(fetchActionPreview).mockRejectedValue(
      makeError({ status: 410, data: { code: 'EXPIRED', detail: 'Este link expirou.' } }),
    )
    renderPage()
    expect(await screen.findByText('Link expirado')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Tentar novamente' })).not.toBeInTheDocument()
  })

  it('não renderiza <main> próprio', async () => {
    vi.mocked(fetchActionPreview).mockResolvedValue(preview)
    const { container } = renderPage()
    await screen.findByRole('dialog')
    expect(container.querySelector('main')).toBeNull()
  })
})
