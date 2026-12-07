import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Dashboard from './Dashboard'
import api from '@/services/api'
import type { DashboardData } from '@/interfaces/Dashboard'

vi.mock('@/services/api', () => ({ default: { get: vi.fn() } }))

const get = vi.mocked(api.get)

const base: DashboardData = {
  referenceDate: '2026-11-26',
  weekStart: '2026-11-23',
  weekEnd: '2026-11-29',
  todayCount: 1,
  weekCount: 3,
  pendingCount: 2,
  weekRevenue: 130.5,
  statusSummary: [
    { status: 'SCHEDULED', count: 4 },
    { status: 'PENDING_CONFIRMATION', count: 2 },
    { status: 'CONFIRMED', count: 1 },
    { status: 'CONCLUDED', count: 7 },
    { status: 'DENIED', count: 1 },
    { status: 'RESCHEDULED', count: 1 },
  ],
  todayAgenda: [
    {
      id: 'a1',
      reservationCode: 'AGD-ABC234',
      startTime: '15:30:00',
      endTime: '16:30:00',
      durationMinutes: 60,
      clientName: 'Maria Souza',
      serviceName: 'Corte feminino',
      professionalName: 'Elisete',
      status: 'PENDING_CONFIRMATION',
    },
  ],
  pendingQuestions: 3,
  reviews: { average: 4.9, total: 128 },
}

function respondWith(data: Partial<DashboardData> = {}) {
  get.mockResolvedValue({ data: { ...base, ...data } })
}

function renderDashboard() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const navigate = vi.fn()
  const onSelectAppointment = vi.fn()
  const onOpenSchedule = vi.fn()
  render(
    <QueryClientProvider client={client}>
      <Dashboard
        navigate={navigate}
        onOpenSchedule={onOpenSchedule}
        onSelectAppointment={onSelectAppointment}
      />
    </QueryClientProvider>,
  )
  return { navigate, onOpenSchedule, onSelectAppointment }
}

const card = (label: string) => screen.getByText(label).parentElement as HTMLElement

beforeEach(() => {
  get.mockReset()
})

describe('Dashboard', () => {
  it('exibe os quatro cards com os valores da API', async () => {
    respondWith()
    renderDashboard()

    await waitFor(() => expect(card('Hoje')).toHaveTextContent('1'))
    expect(card('Esta semana')).toHaveTextContent('3')
    expect(card('Pendentes')).toHaveTextContent('2')
    expect(card('Receita semanal')).toHaveTextContent(/R\$\s*130,50/)
    expect(get).toHaveBeenCalledWith('/dashboard')
  })

  it('lista a agenda de hoje com horário HH:mm e badge do status', async () => {
    respondWith()
    const { onSelectAppointment } = renderDashboard()

    const item = (await screen.findByText('Maria Souza')).closest('button') as HTMLElement
    expect(within(item).getByText('15:30')).toBeInTheDocument()
    expect(within(item).getByText('Aguardando confirmação')).toBeInTheDocument()
    expect(within(item).getByText('Corte feminino')).toBeInTheDocument()

    await userEvent.click(item)
    expect(onSelectAppointment).toHaveBeenCalledWith('a1', '2026-11-26')
  })

  it('resumo por status mostra as seis linhas', async () => {
    respondWith()
    renderDashboard()

    await screen.findByText('Maria Souza')
    const summary = screen.getByText('Resumo por Status').parentElement as HTMLElement
    for (const label of [
      'Agendado',
      'Aguardando confirmação',
      'Confirmado',
      'Concluído',
      'Cancelado',
      'Reagendado',
    ]) {
      expect(within(summary).getByText(label)).toBeInTheDocument()
    }
    expect(within(summary).getByText('7')).toBeInTheDocument()
  })

  it('formata duração de 90 minutos como 1h30', async () => {
    respondWith({
      todayAgenda: [{ ...base.todayAgenda[0], durationMinutes: 90 }],
    })
    renderDashboard()

    expect(await screen.findByText('1h30')).toBeInTheDocument()
  })

  it('formata duração menor que uma hora em minutos e hora cheia em horas', async () => {
    respondWith({
      todayAgenda: [
        { ...base.todayAgenda[0], id: 'a1', durationMinutes: 45 },
        { ...base.todayAgenda[0], id: 'a2', durationMinutes: 120, clientName: 'Outra' },
      ],
    })
    renderDashboard()

    expect(await screen.findByText('45m')).toBeInTheDocument()
    expect(screen.getByText('2h')).toBeInTheDocument()
  })

  it('mostra mensagem quando não há atendimentos hoje', async () => {
    respondWith({ todayCount: 0, todayAgenda: [] })
    renderDashboard()

    expect(await screen.findByText('Nenhum atendimento agendado para hoje.')).toBeInTheDocument()
  })

  it('mostra dúvidas pendentes e avaliações', async () => {
    respondWith()
    renderDashboard()

    expect(await screen.findByText('3 aguardando resposta')).toBeInTheDocument()
    expect(screen.getByText('4.9 ★ · 128 avaliações')).toBeInTheDocument()
  })

  it("mostra 'Nenhuma avaliação ainda' quando average é null", async () => {
    respondWith({ reviews: { average: null, total: 0 } })
    renderDashboard()

    expect(await screen.findByText('Nenhuma avaliação ainda')).toBeInTheDocument()
  })

  it('mostra erro e permite tentar novamente', async () => {
    get.mockRejectedValueOnce(new Error('falhou'))
    renderDashboard()

    expect(await screen.findByText('Não foi possível carregar o dashboard')).toBeInTheDocument()

    respondWith()
    await userEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }))

    expect(await screen.findByText('Maria Souza')).toBeInTheDocument()
    expect(get).toHaveBeenCalledTimes(2)
  })

  it('"Ver completa" abre a agenda no dia de referência', async () => {
    respondWith()
    const { onOpenSchedule } = renderDashboard()

    await userEvent.click(await screen.findByText(/Ver completa/))
    expect(onOpenSchedule).toHaveBeenCalledWith('2026-11-26')
  })
})
