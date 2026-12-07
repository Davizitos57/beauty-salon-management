import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Professionals from './Professionals'
import api from '@/services/api'
import type { Service } from '@/interfaces/Service'

vi.mock('@/services/api', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn() },
}))

const get = vi.mocked(api.get)
const post = vi.mocked(api.post)

const person = (id: string, name: string) => ({
  id,
  name,
  email: `${name.toLowerCase()}@salao.test`,
  cellphoneNumber: '31999990000',
  active: true,
  admin: false,
  mustChangePassword: false,
  serviceIds: [],
})

const HEADERS = { headers: { 'X-CSRF-TOKEN': 't' } }

function renderPage(readOnly = false) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <Professionals ownId="p1" readOnly={readOnly} services={[{ id: 's1', name: 'Manicure' } as Service]} />
    </QueryClientProvider>,
  )
}

beforeEach(() => {
  get.mockReset()
  post.mockReset()
  vi.restoreAllMocks()
  get.mockImplementation(async (url: string) =>
    url === '/csrf'
      ? { data: { token: 't', headerName: 'X-CSRF-TOKEN' } }
      : { data: [person('p1', 'Elisete'), person('p2', 'Juliana')] },
  )
  post.mockResolvedValue({ data: null })
})

describe('Profissionais', () => {
  it('sem acesso de admin só lista as colegas', async () => {
    get.mockResolvedValue({
      data: [{ id: 'p2', name: 'Juliana', cellphoneNumber: '31999990000', serviceIds: ['s1'] }],
    })
    renderPage(true)

    expect(await screen.findByText('Juliana')).toBeInTheDocument()
    expect(screen.getByText('31999990000')).toBeInTheDocument()
    expect(screen.getByText('Manicure')).toBeInTheDocument()
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
    expect(screen.queryByText('Desativada')).not.toBeInTheDocument()
  })

  it('cadastra sem pedir senha', async () => {
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Nova profissional' }))

    await userEvent.type(screen.getByLabelText(/Nome/), 'Bia')
    await userEvent.type(screen.getByLabelText(/E-mail/), 'bia@salao.test')
    await userEvent.type(screen.getByLabelText(/Telefone/), '31988887777')
    await userEvent.click(screen.getByRole('checkbox', { name: 'Manicure' }))
    expect(screen.queryByLabelText(/Senha/)).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    await waitFor(() =>
      expect(post).toHaveBeenCalledWith(
        '/professionals',
        {
          name: 'Bia',
          email: 'bia@salao.test',
          cellphoneNumber: '31988887777',
          serviceIds: ['s1'],
          admin: false,
        },
        HEADERS,
      ),
    )
  })

  it('restaura a senha padrão só de outras contas, após confirmar', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    renderPage()
    await screen.findByText('Juliana')

    expect(screen.queryByRole('button', { name: 'Restaurar senha padrão de Elisete' })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Restaurar senha padrão de Juliana' }))

    expect(confirm).toHaveBeenCalled()
    await waitFor(() =>
      expect(post).toHaveBeenCalledWith('/professionals/p2/reset-password', undefined, HEADERS),
    )
    expect(await screen.findByRole('status')).toHaveTextContent('Senha padrão restaurada')
  })
})
