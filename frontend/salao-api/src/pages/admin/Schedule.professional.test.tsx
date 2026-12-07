import { beforeEach, describe, expect, it, vi } from 'vitest'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Schedule from './Schedule'
import api from '@/services/api'
import type { AgendaAppointment, AgendaResponse, AgendaSummary } from '@/interfaces/Agenda'
import type { Service } from '@/interfaces/Service'

vi.mock('@/services/api', () => ({ default: { get: vi.fn(), patch: vi.fn(), post: vi.fn() } }))

const get = vi.mocked(api.get)
const patch = vi.mocked(api.patch)

const summary: AgendaSummary = {
  total: 1,
  scheduled: 1,
  pendingConfirmation: 0,
  confirmed: 0,
  concluded: 0,
  rescheduled: 0,
  canceled: 0,
  expectedRevenue: 0,
}

const base: AgendaAppointment = {
  id: 'a1',
  reservationCode: 'AGD-ABC234',
  date: '2099-11-26',
  startTime: '15:30:00',
  endTime: '16:30:00',
  durationMinutes: 60,
  status: 'SCHEDULED',
  totalPrice: 40,
  generalObservation: null,
  client: { id: 'c1', name: 'Maria Souza', cellphoneNumber: '31999999999', email: 'm@x.com' },
  serviceNames: 'Manicure',
  professionalNames: 'Juliana',
  items: [
    {
      id: 'i1',
      serviceId: 's1',
      serviceName: 'Manicure',
      professionalId: 'p1',
      professionalName: 'Juliana',
      startDateTime: '2099-11-26T15:30:00',
      endDateTime: '2099-11-26T16:30:00',
      durationMinutes: 60,
      appliedPrice: 40,
      status: 'SCHEDULED',
      observation: null,
    },
  ],
}

const service = (id: string, name: string) =>
  ({ id, name, price: 40, duration: 60, active: true }) as Service

const SERVICES = [service('s1', 'Manicure'), service('s2', 'Pedicure'), service('s3', 'Corte')]

function mockApi(appointment: AgendaAppointment = base) {
  const agenda: AgendaResponse = {
    view: 'DAILY',
    referenceDate: appointment.date,
    startDate: appointment.date,
    endDate: appointment.date,
    statusFilter: [],
    summary,
    days: [{ date: appointment.date, summary, appointments: [appointment] }],
  }
  get.mockImplementation(async (url: string) => {
    if (url === '/appointments/agenda') return { data: agenda }
    return { data: { availableTimes: ['09:00:00'] } }
  })
}

function renderSchedule(props: Partial<React.ComponentProps<typeof Schedule>> = {}) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <Schedule
        services={SERVICES}
        selectedAppointmentId={null}
        onSelectAppointment={vi.fn()}
        initialDate="2099-11-26"
        professional={{ id: 'p1', serviceIds: ['s1', 's2'] }}
        {...props}
      />
    </QueryClientProvider>,
  )
}

const paramsOf = (url: string) =>
  get.mock.calls
    .filter(([u]) => u === url)
    .map(([, config]) => (config as { params: Record<string, unknown> }).params)

beforeEach(() => {
  get.mockReset()
  patch.mockReset()
  vi.restoreAllMocks()
  mockApi()
})

describe('agenda da profissional', () => {
  it('novo agendamento oferece só os serviços dela, sem escolher profissional', async () => {
    renderSchedule()
    await userEvent.click(screen.getByRole('button', { name: /Novo Encaixe|Encaixe/ }))

    await userEvent.click(screen.getByRole('button', { name: /Manicure.*1h/ }))
    expect(screen.getByRole('button', { name: /Pedicure/ })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Corte/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('combobox', { name: 'Profissional' })).not.toBeInTheDocument()
  })

  it('pede disponibilidade da própria profissional também com vários serviços', async () => {
    renderSchedule()
    await userEvent.click(screen.getByRole('button', { name: /Novo Encaixe|Encaixe/ }))
    await userEvent.click(screen.getByRole('button', { name: /Manicure.*1h/ }))
    await userEvent.click(screen.getByRole('button', { name: /Pedicure/ }))

    await waitFor(() =>
      expect(paramsOf('/appointments/availability')).toContainEqual({
        serviceIds: ['s1', 's2'],
        date: '2099-11-26',
        professionalId: 'p1',
      }),
    )
  })

  it('atendimento dividido só pode ser reagendado no mesmo dia', async () => {
    mockApi({ ...base, shared: true })
    renderSchedule({ selectedAppointmentId: 'a1' })
    await userEvent.click(await screen.findByRole('button', { name: /Maria Souza/ }))
    await userEvent.click(screen.getByRole('button', { name: 'Reagendar' }))

    const date = screen.getByLabelText('Nova data')
    expect(date).toHaveValue('2099-11-26')
    expect(date).toBeDisabled()
    expect(screen.getByText(/só o seu horário muda/i)).toBeInTheDocument()
    await waitFor(() =>
      expect(get).toHaveBeenCalledWith('/appointments/a1/reschedule-availability', {
        params: { date: '2099-11-26' },
      }),
    )
  })

  it('serviço cancelado aparece marcado e sem ações', async () => {
    mockApi({ ...base, status: 'DENIED', items: [{ ...base.items[0], status: 'CANCELED' }] })
    renderSchedule({ selectedAppointmentId: 'a1' })
    await userEvent.click(await screen.findByRole('button', { name: /Maria Souza/ }))

    expect(screen.getByText('Serviço cancelado')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Confirmar Atendimento' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cancelar Agendamento' })).not.toBeInTheDocument()
  })

  it.each([
    [true, /A cliente foi avisada por e-mail/],
    [false, /Avise a cliente.*31999999999/],
  ])('após cancelar (avisada: %s) informa sobre o aviso', async (clientNotified, message) => {
    patch.mockResolvedValue({ data: { clientNotified } })
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    renderSchedule({ selectedAppointmentId: 'a1' })
    await userEvent.click(await screen.findByRole('button', { name: /Maria Souza/ }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancelar Agendamento' }))

    expect(confirm).toHaveBeenCalledWith(expect.stringMatching(/receberá um e-mail/))
    expect(await screen.findByRole('status')).toHaveTextContent(message)
  })
})
