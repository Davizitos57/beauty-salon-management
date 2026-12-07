import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Service } from '@/interfaces/Service'
import Scheduling from './Scheduling'

const mutateAsync = vi.fn()
const useAvailability = vi.fn()

vi.mock('@/hooks/useAppointmentMutate', () => ({ useAppointmentMutate: () => ({ mutateAsync }) }))
vi.mock('@/hooks/useAvailability', () => ({
  useAvailability: (...args: unknown[]) => useAvailability(...args),
}))

const service = (id: string, name: string, duration: number, price: number): Service => ({
  id,
  name,
  category: 'HAIR',
  description: `${name} descrição`,
  observations: '',
  price,
  duration,
  popular: false,
  active: true,
})

const corte = service('corte', 'Corte feminino', 60, 90)
const manicure = service('manicure', 'Manicure e pedicure', 45, 70)
const limpeza = service('limpeza', 'Limpeza de pele', 90, 150)
const services = [corte, manicure, limpeza]

function setup(initialService: Service | null = null) {
  const onComplete = vi.fn()
  render(
    <Scheduling
      services={services}
      initialService={initialService}
      onComplete={onComplete}
      onBack={vi.fn()}
      onHome={vi.fn()}
    />,
  )
  return { user: userEvent.setup(), onComplete }
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 1, 10, 0) })
  mutateAsync.mockReset()
  useAvailability.mockReset()
  useAvailability.mockReturnValue({
    data: { availableTimes: ['09:00:00', '11:00:00'] },
    isLoading: false,
    isError: false,
    refetch: vi.fn(),
  })
})

afterEach(() => {
  vi.useRealTimers()
})

describe('Scheduling — seleção de vários serviços', () => {
  it('marca e desmarca serviços sem avançar e mostra o resumo', async () => {
    const { user } = setup()
    const continuar = screen.getByRole('button', { name: 'Continuar' })
    expect(continuar).toBeDisabled()
    expect(screen.getByText('Nenhum serviço selecionado')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Corte feminino/ }))
    expect(screen.getByText(/1 serviço ·/)).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /Manicure e pedicure/ }))

    expect(screen.getByRole('button', { name: /Corte feminino/ })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByText(/2 serviços · 1h45min · R\$ 160,00/)).toBeInTheDocument()
    expect(screen.queryByText('Escolha uma data')).toBeNull()

    await user.click(screen.getByRole('button', { name: /Manicure e pedicure/ }))
    expect(screen.getByText(/1 serviço · 1h · R\$ 90,00/)).toBeInTheDocument()
    expect(continuar).toBeEnabled()
  })

  it('consulta a disponibilidade com todos os serviços escolhidos', async () => {
    const { user } = setup()
    await user.click(screen.getByRole('button', { name: /Corte feminino/ }))
    await user.click(screen.getByRole('button', { name: /Limpeza de pele/ }))
    await user.click(screen.getByRole('button', { name: 'Continuar' }))
    await user.click(screen.getByRole('button', { name: '2' }))

    expect(useAvailability).toHaveBeenLastCalledWith(['corte', 'limpeza'], '2026-12-02')
  })

  it('"Adicionar serviços" volta à seleção mantendo os já escolhidos; "Trocar" recomeça', async () => {
    const { user } = setup(corte)
    expect(screen.getByText('Escolha uma data')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Adicionar serviços' }))
    expect(screen.getByRole('button', { name: /Corte feminino/ })).toHaveAttribute('aria-pressed', 'true')
    await user.click(screen.getByRole('button', { name: /Manicure e pedicure/ }))
    await user.click(screen.getByRole('button', { name: 'Continuar' }))

    expect(screen.getByText('Total')).toBeInTheDocument()
    expect(screen.getByText('1h45min · R$ 160,00')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Trocar' }))
    expect(screen.getByRole('button', { name: /Corte feminino/ })).toHaveAttribute('aria-pressed', 'false')
    expect(screen.getByRole('button', { name: 'Continuar' })).toBeDisabled()
  })

  it('remover um serviço limpa o horário escolhido; o último não pode ser removido', async () => {
    const { user } = setup(corte)
    await user.click(screen.getByRole('button', { name: 'Adicionar serviços' }))
    await user.click(screen.getByRole('button', { name: /Manicure e pedicure/ }))
    await user.click(screen.getByRole('button', { name: 'Continuar' }))
    await user.click(screen.getByRole('button', { name: '2' }))
    await user.click(screen.getByRole('button', { name: '09:00' }))
    expect(screen.getByText(/09:00–10:00/)).toBeInTheDocument()
    expect(screen.getByText(/10:00–10:45/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Remover Manicure e pedicure' }))

    expect(screen.queryByText(/09:00–10:00/)).toBeNull()
    expect(screen.queryByRole('button', { name: /^Remover/ })).toBeNull()
    expect(screen.getByRole('button', { name: 'Continuar' })).toBeDisabled()
  })

  it('avisa quando os serviços juntos não cabem no dia', async () => {
    useAvailability.mockReturnValue({
      data: { availableTimes: [] },
      isLoading: false,
      isError: false,
      refetch: vi.fn(),
    })
    const { user } = setup(corte)
    await user.click(screen.getByRole('button', { name: 'Adicionar serviços' }))
    await user.click(screen.getByRole('button', { name: /Limpeza de pele/ }))
    await user.click(screen.getByRole('button', { name: 'Continuar' }))
    await user.click(screen.getByRole('button', { name: '2' }))

    expect(screen.getByText(/Esses serviços juntos \(2h30min\) não cabem neste dia/)).toBeInTheDocument()
  })

  it('envia os serviços encadeados a partir do horário escolhido', async () => {
    mutateAsync.mockResolvedValue({
      id: 'a1',
      reservationCode: 'AGD-ABC234',
      client: { id: 'c1', name: 'Ana', cellphoneNumber: '31999990000', email: null },
      status: 'SCHEDULED',
      generalObservation: null,
      createdAt: '2026-11-29T10:00:00',
      totalPrice: 160,
      items: [
        {
          id: 'i1', serviceId: 'corte', serviceName: 'Corte feminino', professionalId: 'p1', professionalName: 'Ana',
          startDateTime: '2026-12-02T09:00:00', endDateTime: '2026-12-02T10:00:00', plannedDuration: 60,
          appliedPrice: 90, status: 'SCHEDULED', observation: null,
        },
        {
          id: 'i2', serviceId: 'manicure', serviceName: 'Manicure e pedicure', professionalId: 'p2', professionalName: 'Bruno',
          startDateTime: '2026-12-02T10:00:00', endDateTime: '2026-12-02T10:45:00', plannedDuration: 45,
          appliedPrice: 70, status: 'SCHEDULED', observation: null,
        },
      ],
    })
    const { user, onComplete } = setup()

    await user.click(screen.getByRole('button', { name: /Corte feminino/ }))
    await user.click(screen.getByRole('button', { name: /Manicure e pedicure/ }))
    await user.click(screen.getByRole('button', { name: 'Continuar' }))
    await user.click(screen.getByRole('button', { name: '2' }))
    await user.click(screen.getByRole('button', { name: '09:00' }))
    await user.click(screen.getByRole('button', { name: 'Continuar' }))

    expect(screen.getByText('Duração total')).toBeInTheDocument()
    await user.type(screen.getByPlaceholderText('Ana Luíza Santos'), 'Ana')
    await user.type(screen.getByPlaceholderText('(11) 99999-9999'), '31999990000')
    await user.click(screen.getByRole('button', { name: 'Confirmar Agendamento' }))

    await waitFor(() => expect(mutateAsync).toHaveBeenCalledTimes(1))
    expect(mutateAsync.mock.calls[0][0].items).toEqual([
      { serviceId: 'corte', date: '2026-12-02', startTime: '09:00' },
      { serviceId: 'manicure', date: '2026-12-02', startTime: '10:00' },
    ])

    const success = await screen.findByText('Agendamento Confirmado!')
    expect(success).toBeInTheDocument()
    const card = screen.getByText('Resumo do agendamento').parentElement as HTMLElement
    expect(within(card).getByText(/09:00–10:00 · Ana/)).toBeInTheDocument()
    expect(within(card).getByText(/10:00–10:45 · Bruno/)).toBeInTheDocument()
    expect(within(card).getByText('R$ 160,00')).toBeInTheDocument()
    expect(onComplete).toHaveBeenCalled()
  })
})
