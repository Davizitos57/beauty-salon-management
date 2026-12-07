import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Reviews from './Reviews'
import api from '@/services/api'
import type { ReviewList } from '@/interfaces/Review'

vi.mock('@/services/api', () => ({ default: { get: vi.fn() } }))

const get = vi.mocked(api.get)

const base: ReviewList = {
  average: 4.5,
  total: 2,
  distribution: { '5': 1, '4': 1, '3': 0, '2': 0, '1': 0 },
  reviews: [
    {
      id: 'r1',
      clientName: 'Ana Luíza Santos',
      serviceName: 'Corte feminino',
      professionalName: 'Elisete',
      reservationCode: 'AGD-ABC234',
      nota: 5,
      comentario: 'Perfeito!',
      dataPostagem: '2026-11-28',
    },
    {
      id: 'r2',
      clientName: 'Mariana Vieira',
      serviceName: 'Coloração',
      professionalName: 'Joana',
      reservationCode: 'AGD-XYZ789',
      nota: 4,
      comentario: null,
      dataPostagem: '2026-11-27',
    },
  ],
}

function renderPage(data: Partial<ReviewList> = {}) {
  get.mockResolvedValue({ data: { ...base, ...data } })
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={client}>
      <Reviews />
    </QueryClientProvider>,
  )
}

describe('Reviews (admin)', () => {
  beforeEach(() => vi.clearAllMocks())

  it('mostra média, total e distribuição do backend', async () => {
    renderPage()

    expect(await screen.findByText('4.5')).toBeInTheDocument()
    expect(screen.getByText('2 avaliações')).toBeInTheDocument()
    expect(get).toHaveBeenCalledWith('/reviews')
  })

  it('mostra serviço, profissional e código da reserva de cada avaliação', async () => {
    renderPage()

    expect(await screen.findByText(/Corte feminino · Elisete/)).toBeInTheDocument()
    expect(screen.getByText(/AGD-ABC234/)).toBeInTheDocument()
    expect(screen.getByText(/Coloração · Joana/)).toBeInTheDocument()
  })

  it('filtra por estrelas', async () => {
    renderPage()
    const user = userEvent.setup()

    await screen.findByText('Ana Luíza Santos')
    await user.click(screen.getByRole('button', { name: /5★/ }))

    expect(screen.getByText('Ana Luíza Santos')).toBeInTheDocument()
    expect(screen.queryByText('Mariana Vieira')).not.toBeInTheDocument()
  })

  it('lista vazia não quebra nem mostra NaN', async () => {
    renderPage({
      average: null,
      total: 0,
      distribution: { '5': 0, '4': 0, '3': 0, '2': 0, '1': 0 },
      reviews: [],
    })

    expect(await screen.findByText('Nenhuma avaliação ainda')).toBeInTheDocument()
    expect(screen.queryByText(/NaN/)).not.toBeInTheDocument()
  })

  it('sem comentário não mostra aspas', async () => {
    renderPage()

    await screen.findByText('Mariana Vieira')
    expect(screen.queryAllByText(/“/)).toHaveLength(1)
  })

  it('erro mostra tentar novamente', async () => {
    get.mockRejectedValue(new Error('falha'))
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    render(
      <QueryClientProvider client={client}>
        <Reviews />
      </QueryClientProvider>,
    )

    expect(await screen.findByRole('button', { name: 'Tentar novamente' })).toBeInTheDocument()
  })
})
