import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AxiosError, type AxiosResponse } from 'axios'
import ReviewPage from './ReviewPage'
import { fetchReviewForm, createReview } from '@/services/reviewApi'
import type { ReviewForm } from '@/interfaces/Review'

vi.mock('@/services/reviewApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/services/reviewApi')>()),
  fetchReviewForm: vi.fn(),
  createReview: vi.fn(),
}))

const httpError = (status: number, data: unknown = {}) =>
  new AxiosError('msg', undefined, undefined, undefined, { status, data } as AxiosResponse)

const form: ReviewForm = {
  allowed: true,
  alreadyReviewed: false,
  reservationCode: 'AGD-7K2M9P',
  clientName: 'Maria',
  serviceName: 'Corte feminino',
  professionalName: 'Ana',
  date: '2026-11-29',
  startTime: '14:30:00',
  items: [],
}

function renderPage(token: string | null = 'tok') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <ReviewPage token={token} />
    </QueryClientProvider>,
  )
}

describe('ReviewPage', () => {
  beforeEach(() => vi.clearAllMocks())

  it('mostra o serviço e o profissional do atendimento', async () => {
    vi.mocked(fetchReviewForm).mockResolvedValue(form)
    renderPage()

    expect(await screen.findByText('Corte feminino')).toBeInTheDocument()
    expect(screen.getByText('Ana')).toBeInTheDocument()
    expect(screen.getByText('AGD-7K2M9P')).toBeInTheDocument()
  })

  it('botão desabilitado sem nota', async () => {
    vi.mocked(fetchReviewForm).mockResolvedValue(form)
    renderPage()

    expect(await screen.findByRole('button', { name: 'Enviar avaliação' })).toBeDisabled()
  })

  it('envia token, nota e comentário', async () => {
    vi.mocked(fetchReviewForm).mockResolvedValue(form)
    vi.mocked(createReview).mockResolvedValue(undefined)
    renderPage('meu-token')
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: '4 estrelas' }))
    await user.type(screen.getByRole('textbox'), 'Adorei')
    await user.click(screen.getByRole('button', { name: 'Enviar avaliação' }))

    expect(await screen.findByText('Obrigada pela avaliação!')).toBeInTheDocument()
    expect(vi.mocked(createReview).mock.calls[0][0]).toEqual({
      token: 'meu-token',
      nota: 4,
      comentario: 'Adorei',
    })
  })

  it('sem token mostra link inválido sem chamar a API', () => {
    renderPage(null)

    expect(screen.getByText('Link inválido')).toBeInTheDocument()
    expect(fetchReviewForm).not.toHaveBeenCalled()
  })

  it('409 ao enviar mostra que já avaliou', async () => {
    vi.mocked(fetchReviewForm).mockResolvedValue(form)
    vi.mocked(createReview).mockRejectedValue(httpError(409))
    renderPage()
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: '5 estrelas' }))
    await user.click(screen.getByRole('button', { name: 'Enviar avaliação' }))

    expect(await screen.findByText('Você já avaliou este atendimento')).toBeInTheDocument()
  })

  it('410 ao carregar mostra link expirado', async () => {
    vi.mocked(fetchReviewForm).mockRejectedValue(
      httpError(410, { detail: 'Este link expirou. Entre em contato com o salão.' }),
    )
    renderPage()

    expect(await screen.findByText('Link expirado')).toBeInTheDocument()
    expect(screen.getByText('Este link expirou. Entre em contato com o salão.')).toBeInTheDocument()
  })

  it('já avaliado não mostra o formulário', async () => {
    vi.mocked(fetchReviewForm).mockResolvedValue({ ...form, allowed: false, alreadyReviewed: true })
    renderPage()

    expect(await screen.findByText('Você já avaliou este atendimento')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Enviar avaliação' })).not.toBeInTheDocument()
  })

  it('atendimento ainda não elegível mostra indisponível', async () => {
    vi.mocked(fetchReviewForm).mockResolvedValue({ ...form, allowed: false })
    renderPage()

    expect(await screen.findByText('Avaliação ainda não disponível')).toBeInTheDocument()
  })
})
