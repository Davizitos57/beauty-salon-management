import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import App from './App'
import api from '@/services/api'

vi.mock('@/services/api', () => ({ default: { get: vi.fn(), patch: vi.fn(), post: vi.fn(), put: vi.fn() } }))

const get = vi.mocked(api.get)
const post = vi.mocked(api.post)

const PROFESSIONAL = {
  username: 'juliana@salao.test',
  role: 'PROFESSIONAL',
  name: 'Juliana Costa',
  professionalId: 'p1',
  serviceIds: ['s1'],
}

const ADMIN = { username: 'admin', role: 'ADMIN', name: 'admin', professionalId: null, serviceIds: [] }

const DASHBOARD = {
  referenceDate: '2026-12-08',
  weekStart: '2026-12-07',
  weekEnd: '2026-12-13',
  todayCount: 0,
  weekCount: 0,
  pendingCount: 0,
  weekRevenue: 0,
  statusSummary: [],
  todayAgenda: [],
  pendingQuestions: null,
  reviews: { average: null, total: 0 },
}

function renderApp(session: object) {
  get.mockImplementation(async (url: string) => {
    if (url === '/auth/me') return { data: session }
    if (url === '/csrf') return { data: { token: 't', headerName: 'X-CSRF-TOKEN' } }
    if (url === '/dashboard') return { data: DASHBOARD }
    return { data: [] }
  })
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <App />
    </QueryClientProvider>,
  )
  return client
}

const requested = () => get.mock.calls.map(([url]) => url)

beforeEach(() => {
  get.mockReset()
  post.mockReset()
  post.mockResolvedValue({ data: null })
  sessionStorage.setItem('salao-admin-view', 'admin-manage-services')
})

describe('área restrita por perfil', () => {
  it('profissional não abre tela de admin nem busca dados de admin', async () => {
    renderApp(PROFESSIONAL)

    expect(await screen.findByRole('heading', { name: 'Dashboard' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Meu expediente' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Serviços' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Dúvidas' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Profissionais' })).toBeInTheDocument()
    expect(screen.getByText('Painel da Profissional')).toBeInTheDocument()
    expect(screen.getByText('Juliana Costa')).toBeInTheDocument()
    await waitFor(() => expect(requested()).toContain('/questions'))
    expect(requested()).not.toContain('/services/admin')
  })

  it('admin mantém o menu completo', async () => {
    renderApp(ADMIN)

    expect(await screen.findByRole('button', { name: 'Serviços' })).toBeInTheDocument()
    expect(screen.getByText('Painel Administrativo')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Meu expediente' })).not.toBeInTheDocument()
  })

  it('com a senha padrão só mostra a troca de senha', async () => {
    renderApp({ ...PROFESSIONAL, mustChangePassword: true })

    expect(await screen.findByRole('heading', { name: 'Crie sua senha' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Meu expediente' })).not.toBeInTheDocument()
    expect(requested()).not.toContain('/dashboard')
  })

  it('depois de trocar a senha volta ao login', async () => {
    renderApp({ ...PROFESSIONAL, mustChangePassword: true })
    const put = vi.mocked(api.put)
    put.mockResolvedValue({ data: null })

    await userEvent.type(await screen.findByLabelText(/Senha atual/), 'padrao-123')
    await userEvent.type(screen.getByLabelText(/^Nova senha/), 'minha-senha-nova')
    await userEvent.type(screen.getByLabelText(/Repita a nova senha/), 'minha-senha-nova')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar nova senha' }))

    expect(put).toHaveBeenCalledWith(
      '/me/password',
      { currentPassword: 'padrao-123', newPassword: 'minha-senha-nova' },
      { headers: { 'X-CSRF-TOKEN': 't' } },
    )
    expect(await screen.findByText(/Senha alterada/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Entrar' })).toBeInTheDocument()
  })

  it('sair apaga os dados em cache', async () => {
    const client = renderApp(PROFESSIONAL)
    await screen.findByRole('button', { name: 'Meu expediente' })
    client.setQueryData(['agenda', 'qualquer'], { segredo: true })

    await userEvent.click(screen.getByRole('button', { name: 'Sair' }))

    await waitFor(() => expect(client.getQueryData(['agenda', 'qualquer'])).toBeUndefined())
  })
})
