import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Schedule from './Schedule'
import api from '@/services/api'
import type { AgendaAppointment, AgendaDay, AgendaResponse, AgendaSummary } from '@/interfaces/Agenda'
import type { Service } from '@/interfaces/Service'

vi.mock('@/services/api', () => ({ default: { get: vi.fn(), patch: vi.fn(), post: vi.fn() } }))

const get = vi.mocked(api.get)
const patch = vi.mocked(api.patch)
const post = vi.mocked(api.post)

const emptySummary: AgendaSummary = {
  total: 0,
  scheduled: 0,
  pendingConfirmation: 0,
  confirmed: 0,
  concluded: 0,
  rescheduled: 0,
  canceled: 0,
  expectedRevenue: 0,
}

const appt: AgendaAppointment = {
  id: 'a1',
  reservationCode: 'AGD-ABC234',
  date: '2026-11-26',
  startTime: '15:30:00',
  endTime: '16:30:00',
  durationMinutes: 60,
  status: 'PENDING_CONFIRMATION',
  totalPrice: 80,
  generalObservation: null,
  client: { id: 'c1', name: 'Maria Souza', cellphoneNumber: '31999999999', email: 'm@x.com' },
  serviceNames: 'Corte feminino',
  professionalNames: 'Elisete',
  items: [
    {
      id: 'i1',
      serviceId: 's1',
      serviceName: 'Corte feminino',
      professionalId: 'p1',
      professionalName: 'Elisete',
      startDateTime: '2026-11-26T15:30:00',
      endDateTime: '2026-11-26T16:30:00',
      durationMinutes: 60,
      appliedPrice: 80,
      status: 'SCHEDULED',
      observation: null,
    },
  ],
}

function day(date: string, appointments: AgendaAppointment[] = []): AgendaDay {
  return {
    date,
    summary: { ...emptySummary, total: appointments.length, pendingConfirmation: appointments.length },
    appointments,
  }
}

function dailyResponse(): AgendaResponse {
  return {
    view: 'DAILY',
    referenceDate: '2026-11-26',
    startDate: '2026-11-26',
    endDate: '2026-11-26',
    statusFilter: [],
    summary: emptySummary,
    days: [day('2026-11-26', [appt])],
  }
}

function weeklyResponse(): AgendaResponse {
  const dates = ['23', '24', '25', '26', '27', '28', '29'].map((d) => `2026-11-${d}`)
  return {
    ...dailyResponse(),
    view: 'WEEKLY',
    startDate: '2026-11-23',
    endDate: '2026-11-29',
    days: dates.map((d) => day(d, d === '2026-11-26' ? [appt] : [])),
  }
}

const SERVICE = {
  id: 's1',
  name: 'Corte feminino',
  category: 'HAIR',
  description: '',
  observations: '',
  price: 80,
  duration: 60,
  popular: false,
  active: true,
} as Service

const SERVICE_2 = {
  ...SERVICE,
  id: 's2',
  name: 'Escova modeladora',
  price: 60,
  duration: 40,
} as Service

const AVAILABILITY = {
  date: '2026-12-02',
  serviceId: 's1',
  durationMinutes: 60,
  availableTimes: ['09:00:00', '14:00:00'],
}

const PROFESSIONALS = [
  { id: 'p1', name: 'Ana' },
  { id: 'p2', name: 'Joana' },
]

function emptyResponse(): AgendaResponse {
  return { ...dailyResponse(), days: [day('2026-11-26')] }
}

/** Responde cada rota da API; a agenda pode ser trocada por teste. */
function routeGet(agenda: AgendaResponse = dailyResponse()) {
  get.mockImplementation(async (url: string) => {
    if (url === '/appointments/agenda') return { data: agenda }
    if (url === '/appointments/availability') return { data: AVAILABILITY }
    if (url.endsWith('/reschedule-availability')) return { data: AVAILABILITY }
    if (url.endsWith('/professionals')) return { data: PROFESSIONALS }
    throw new Error(`rota inesperada: ${url}`)
  })
}

function apiError(detail: string, status = 400) {
  return Object.assign(new Error('erro'), {
    isAxiosError: true,
    response: { status, data: { detail } },
  })
}

/** Datas (params) das chamadas feitas a `url`. */
function callsTo(url: string) {
  return get.mock.calls
    .filter(([u]) => u === url)
    .map(([, config]) => (config as { params: Record<string, unknown> }).params)
}

function renderSchedule(props: Partial<React.ComponentProps<typeof Schedule>> = {}) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const onSelectAppointment = vi.fn()
  const { unmount } = render(
    <QueryClientProvider client={client}>
      <Schedule
        services={[SERVICE, SERVICE_2]}
        selectedAppointmentId={null}
        onSelectAppointment={onSelectAppointment}
        initialDate="2026-11-26"
        {...props}
      />
    </QueryClientProvider>,
  )
  return { onSelectAppointment, unmount }
}

beforeEach(() => {
  get.mockReset()
  patch.mockReset()
  post.mockReset()
  routeGet()
})

describe('Schedule', () => {
  it('lista a visão diária a partir da API', async () => {
    renderSchedule()

    const item = (await screen.findByText('Maria Souza')).closest('button') as HTMLElement
    expect(within(item).getByText('15:30')).toBeInTheDocument()
    expect(within(item).getByText('Aguardando confirmação')).toBeInTheDocument()
    expect(get).toHaveBeenCalledWith(
      '/appointments/agenda',
      expect.objectContaining({
        params: { view: 'DAILY', date: '2026-11-26', status: undefined },
      }),
    )
  })

  it('mostra 7 colunas na visão semanal', async () => {
    renderSchedule()
    await screen.findByText('Maria Souza')

    get.mockResolvedValue({ data: weeklyResponse() })
    await userEvent.click(screen.getByRole('button', { name: 'Semanal' }))

    await waitFor(() => expect(screen.getByText(/Semana de 23\/11/)).toBeInTheDocument())
    for (const label of ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom']) {
      expect(screen.getByText(label)).toBeInTheDocument()
    }
    expect(screen.getByText('Maria')).toBeInTheDocument()
    expect(get).toHaveBeenLastCalledWith(
      '/appointments/agenda',
      expect.objectContaining({ params: expect.objectContaining({ view: 'WEEKLY' }) }),
    )
  })

  it('filtrar por "Aguardando confirmação" refaz a busca com o status', async () => {
    renderSchedule()
    await screen.findByText('Maria Souza')

    await userEvent.selectOptions(screen.getByLabelText('Filtrar por status'), 'pendente_confirmacao')

    await waitFor(() =>
      expect(get).toHaveBeenLastCalledWith(
        '/appointments/agenda',
        expect.objectContaining({
          params: { view: 'DAILY', date: '2026-11-26', status: ['PENDING_CONFIRMATION'] },
        }),
      ),
    )
  })

  it('mostra erro e tenta novamente', async () => {
    get.mockRejectedValueOnce(new Error('boom'))
    renderSchedule()

    expect(await screen.findByText('Não foi possível carregar a agenda')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }))

    expect(await screen.findByText('Maria Souza')).toBeInTheDocument()
  })

  it('abre o detalhe do atendimento selecionado e confirma pelo PATCH', async () => {
    patch.mockResolvedValue({ data: {} })
    renderSchedule({ selectedAppointmentId: 'a1' })

    expect(await screen.findByText('Atendimento AGD-ABC234')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Atendimento' }))

    await waitFor(() =>
      expect(patch).toHaveBeenCalledWith('/appointments/a1/status', { status: 'CONFIRMED' }),
    )
  })

  it('"Todos" esconde o filtro e o Encaixe está habilitado', async () => {
    renderSchedule()
    await screen.findByText('Maria Souza')

    expect(screen.getByRole('button', { name: /Encaixe/ })).toBeEnabled()
  })
})

describe('Encaixe', () => {
  async function openEncaixe() {
    routeGet(emptyResponse())
    renderSchedule()
    await screen.findByText('Nenhum atendimento')
    await userEvent.click(screen.getByRole('button', { name: /^Encaixe$/ }))
    await screen.findByText('Novo Encaixe')
  }

  async function fillClientAndService() {
    await userEvent.type(screen.getByPlaceholderText('Ana Luíza Santos'), 'Ana Luíza')
    await userEvent.type(screen.getByPlaceholderText('(11) 99999-9999'), '31999990000')
    await userEvent.click(screen.getByRole('button', { name: /Corte feminino/ }))
  }

  it('cria o agendamento sem profissional e sem status, só com dígitos no telefone', async () => {
    post.mockResolvedValue({
      data: { id: 'a2', items: [{ startDateTime: '2026-11-27T09:00:00' }] },
    })
    await openEncaixe()
    await fillClientAndService()

    await userEvent.click(await screen.findByRole('button', { name: '09:00' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Encaixe' }))

    await waitFor(() => expect(post).toHaveBeenCalledTimes(1))
    const [url, body] = post.mock.calls[0]
    expect(url).toBe('/appointments')
    expect(body).toEqual({
      client: { name: 'Ana Luíza', cellphoneNumber: '31999990000', email: '' },
      items: [{ serviceId: 's1', date: '2026-11-26', startTime: '09:00:00' }],
    })
    expect(body).not.toHaveProperty('status')
    // acompanha o agendamento criado: a agenda passa a buscar o dia dele
    await waitFor(() =>
      expect(callsTo('/appointments/agenda').some((p) => p.date === '2026-11-27')).toBe(true),
    )
  })

  it('vários serviços: envia os itens encadeados, sem escolha de profissional', async () => {
    post.mockResolvedValue({
      data: { id: 'a2', items: [{ startDateTime: '2026-11-26T09:00:00' }] },
    })
    await openEncaixe()
    await fillClientAndService()
    await userEvent.click(screen.getByRole('button', { name: /Escova modeladora/ }))

    expect(screen.getByText(/2 serviços · 1h40min/)).toBeInTheDocument()
    expect(screen.queryByLabelText('Profissional')).not.toBeInTheDocument()
    await waitFor(() =>
      expect(callsTo('/appointments/availability')).toContainEqual({
        serviceIds: ['s1', 's2'],
        date: '2026-11-26',
      }),
    )

    await userEvent.click(await screen.findByRole('button', { name: '09:00' }))
    expect(screen.getByText('09:00–10:00')).toBeInTheDocument()
    expect(screen.getByText('10:00–10:40')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Encaixe' }))

    await waitFor(() => expect(post).toHaveBeenCalledTimes(1))
    expect(post.mock.calls[0][1]).toMatchObject({
      items: [
        { serviceId: 's1', date: '2026-11-26', startTime: '09:00' },
        { serviceId: 's2', date: '2026-11-26', startTime: '10:00' },
      ],
    })
  })

  it('desmarcar o serviço volta a pedir a seleção e remove o horário escolhido', async () => {
    await openEncaixe()
    await fillClientAndService()
    await userEvent.click(await screen.findByRole('button', { name: '09:00' }))

    await userEvent.click(screen.getByRole('button', { name: /Corte feminino/ }))

    expect(screen.getByText('Selecione um serviço para ver os horários livres.')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Encaixe' }))
    expect(await screen.findByText('Selecione pelo menos um serviço')).toBeInTheDocument()
    expect(post).not.toHaveBeenCalled()
  })

  it('lista os profissionais do serviço e envia o escolhido', async () => {
    post.mockResolvedValue({
      data: { id: 'a2', items: [{ startDateTime: '2026-11-26T09:00:00' }] },
    })
    await openEncaixe()
    await fillClientAndService()

    const select = await screen.findByLabelText('Profissional')
    expect(within(select).getByRole('option', { name: 'Sem preferência' })).toBeInTheDocument()
    await userEvent.selectOptions(select, 'p2')

    await waitFor(() =>
      expect(callsTo('/appointments/availability').some((p) => p.professionalId === 'p2')).toBe(true),
    )
    await userEvent.click(await screen.findByRole('button', { name: '09:00' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Encaixe' }))

    await waitFor(() => expect(post).toHaveBeenCalled())
    expect(post.mock.calls[0][1]).toMatchObject({ items: [{ professionalId: 'p2' }] })
  })

  it('mostra o erro do backend e mantém o painel aberto', async () => {
    post.mockRejectedValue(apiError('Já existe um agendamento neste horário'))
    await openEncaixe()
    await fillClientAndService()

    await userEvent.click(await screen.findByRole('button', { name: '09:00' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Encaixe' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Já existe um agendamento neste horário')
    expect(screen.getByText('Novo Encaixe')).toBeInTheDocument()
  })
})

describe('Reagendar', () => {
  beforeEach(() => {
    // "agora": antes do atendimento de 26/11 às 15:30
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-11-20T10:00:00'))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  async function openReschedule() {
    renderSchedule({ selectedAppointmentId: 'a1' })
    await userEvent.click(await screen.findByRole('button', { name: 'Reagendar' }))
    fireEvent.change(screen.getByLabelText('Nova data'), { target: { value: '2026-12-02' } })
  }

  it('busca os horários em que o agendamento inteiro cabe e reagenda pelo PATCH', async () => {
    patch.mockResolvedValue({ data: {} })
    await openReschedule()

    await userEvent.click(await screen.findByRole('button', { name: '14:00' }))
    await userEvent.type(screen.getByPlaceholderText('Ex.: imprevisto da profissional'), 'Imprevisto')
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar reagendamento' }))

    await waitFor(() =>
      expect(patch).toHaveBeenCalledWith('/appointments/a1/reschedule', {
        date: '2026-12-02',
        startTime: '14:00:00',
        reason: 'Imprevisto',
      }),
    )
    expect(callsTo('/appointments/a1/reschedule-availability')).toContainEqual({ date: '2026-12-02' })
    expect(callsTo('/appointments/availability')).toEqual([])
    // acompanha o agendamento para o novo dia e avisa que a cliente receberá o e-mail
    await waitFor(() =>
      expect(callsTo('/appointments/agenda').some((p) => p.date === '2026-12-02')).toBe(true),
    )
    expect(await screen.findByRole('status')).toHaveTextContent(
      'Agendamento reagendado. A cliente será avisada por e-mail.',
    )
  })

  it('avisa que a cliente será notificada por e-mail e que o motivo é enviado a ela', async () => {
    await openReschedule()

    expect(screen.getByText('A cliente será avisada por e-mail.')).toBeInTheDocument()
    expect(screen.getByText('O motivo é enviado à cliente por e-mail.')).toBeInTheDocument()
  })

  it('cliente sem e-mail: pede para avisar por telefone ou WhatsApp', async () => {
    const noEmail = { ...appt, client: { ...appt.client!, email: null } }
    routeGet({ ...dailyResponse(), days: [day('2026-11-26', [noEmail])] })
    patch.mockResolvedValue({ data: {} })
    await openReschedule()

    expect(
      screen.getByText('Cliente sem e-mail cadastrado: avise por telefone ou WhatsApp (31999999999).'),
    ).toBeInTheDocument()
    expect(screen.queryByText('O motivo é enviado à cliente por e-mail.')).not.toBeInTheDocument()

    await userEvent.click(await screen.findByRole('button', { name: '14:00' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar reagendamento' }))
    expect(await screen.findByRole('status')).toHaveTextContent(
      'Agendamento reagendado. Avise a cliente por telefone ou WhatsApp.',
    )
  })

  it('mostra o erro do backend e mantém o formulário', async () => {
    patch.mockRejectedValue(apiError('Já existe um agendamento neste horário'))
    await openReschedule()

    await userEvent.click(await screen.findByRole('button', { name: '14:00' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar reagendamento' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Já existe um agendamento neste horário')
    expect(screen.getByLabelText('Nova data')).toBeInTheDocument()
    await waitFor(() =>
      expect(callsTo('/appointments/a1/reschedule-availability').length).toBeGreaterThanOrEqual(2),
    )
  })

  it('não oferece Reagendar para atendimento que já passou', async () => {
    vi.setSystemTime(new Date('2026-11-27T10:00:00'))
    renderSchedule({ selectedAppointmentId: 'a1' })

    await screen.findByText('Atendimento AGD-ABC234')
    expect(screen.queryByRole('button', { name: 'Reagendar' })).not.toBeInTheDocument()
  })

  it('não oferece Reagendar para concluído ou cancelado', async () => {
    for (const status of ['CONCLUDED', 'DENIED'] as const) {
      routeGet({ ...dailyResponse(), days: [day('2026-11-26', [{ ...appt, status }])] })
      const { unmount } = renderSchedule({ selectedAppointmentId: 'a1' })
      await screen.findByText('Atendimento AGD-ABC234')
      expect(screen.queryByRole('button', { name: 'Reagendar' })).not.toBeInTheDocument()
      unmount()
    }
  })
})

describe('Confirmar e Cancelar', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  async function openDetail() {
    renderSchedule({ selectedAppointmentId: 'a1' })
    await screen.findByText('Atendimento AGD-ABC234')
  }

  it('confirmar envia CONFIRMED, avisa e volta o filtro para "Todos"', async () => {
    patch.mockResolvedValue({ data: {} })
    await openDetail()
    await userEvent.selectOptions(screen.getByLabelText('Filtrar por status'), 'pendente_confirmacao')

    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Atendimento' }))

    await waitFor(() =>
      expect(patch).toHaveBeenCalledWith('/appointments/a1/status', { status: 'CONFIRMED' }),
    )
    expect(await screen.findByRole('status')).toHaveTextContent('Atendimento confirmado')
    expect(screen.getByLabelText('Filtrar por status')).toHaveValue('todos')
  })

  it('cancelar pede confirmação, envia DENIED e fecha o painel', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    patch.mockResolvedValue({ data: {} })
    await openDetail()

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar Agendamento' }))

    await waitFor(() =>
      expect(patch).toHaveBeenCalledWith('/appointments/a1/status', { status: 'DENIED' }),
    )
    expect(await screen.findByRole('status')).toHaveTextContent('Agendamento cancelado')
    await waitFor(() =>
      expect(screen.queryByText('Atendimento AGD-ABC234')).not.toBeInTheDocument(),
    )
    expect(screen.queryByText(/Atendimento não encontrado/)).not.toBeInTheDocument()
  })

  it('cancelar sem confirmar no diálogo não chama a API', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false)
    await openDetail()

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar Agendamento' }))

    expect(patch).not.toHaveBeenCalled()
    expect(screen.getByText('Atendimento AGD-ABC234')).toBeInTheDocument()
  })

  it('agendamento reagendado pode ser confirmado ou concluído', async () => {
    routeGet({ ...dailyResponse(), days: [day('2026-11-26', [{ ...appt, status: 'RESCHEDULED' }])] })
    await openDetail()

    expect(screen.getByRole('button', { name: 'Confirmar Atendimento' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Marcar como Concluído' })).toBeInTheDocument()
  })

  it('mostra o motivo do backend e recarrega a agenda quando o estado mudou por fora', async () => {
    patch.mockRejectedValue(apiError('O agendamento já possui este status'))
    await openDetail()
    const before = callsTo('/appointments/agenda').length

    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Atendimento' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('O agendamento já possui este status')
    await waitFor(() => expect(callsTo('/appointments/agenda').length).toBeGreaterThan(before))
  })

  it('desabilita os botões enquanto a requisição está em andamento', async () => {
    patch.mockReturnValue(new Promise(() => {}))
    await openDetail()

    await userEvent.click(screen.getByRole('button', { name: 'Confirmar Atendimento' }))

    await waitFor(() => expect(screen.getByRole('button', { name: 'Confirmar Atendimento' })).toBeDisabled())
    expect(screen.getByRole('button', { name: 'Cancelar Agendamento' })).toBeDisabled()
  })

  it('não mostra ações para atendimento concluído ou cancelado', async () => {
    for (const status of ['CONCLUDED', 'DENIED'] as const) {
      routeGet({ ...dailyResponse(), days: [day('2026-11-26', [{ ...appt, status }])] })
      const { unmount } = renderSchedule({ selectedAppointmentId: 'a1' })
      await screen.findByText('Atendimento AGD-ABC234')

      expect(screen.queryByRole('button', { name: 'Confirmar Atendimento' })).not.toBeInTheDocument()
      expect(screen.queryByRole('button', { name: 'Marcar como Concluído' })).not.toBeInTheDocument()
      expect(screen.queryByRole('button', { name: 'Cancelar Agendamento' })).not.toBeInTheDocument()
      unmount()
    }
  })
})
