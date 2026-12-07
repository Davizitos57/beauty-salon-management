import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import MyData from './MyData'
import api from '@/services/api'

vi.mock('@/services/api', () => ({ default: { get: vi.fn(), put: vi.fn() } }))

const get = vi.mocked(api.get)
const put = vi.mocked(api.put)

const PROFILE = { name: 'Juliana', email: 'juliana@salao.test', cellphoneNumber: '31999990000' }

function renderPage(onSessionEnded = vi.fn()) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <MyData onSessionEnded={onSessionEnded} />
    </QueryClientProvider>,
  )
  return onSessionEnded
}

beforeEach(() => {
  get.mockReset()
  put.mockReset()
  get.mockImplementation(async (url: string) =>
    url === '/csrf' ? { data: { token: 't', headerName: 'X-CSRF-TOKEN' } } : { data: PROFILE },
  )
})

describe('Meus dados', () => {
  it.each([
    [false, 0],
    [true, 1],
  ])('salva os dados (novo login: %s)', async (reloginRequired, calls) => {
    put.mockResolvedValue({ data: { reloginRequired } })
    const onSessionEnded = renderPage()

    const name = await screen.findByDisplayValue('Juliana')
    await userEvent.type(name, ' Costa')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar dados' }))

    await waitFor(() =>
      expect(put).toHaveBeenCalledWith('/me', { ...PROFILE, name: 'Juliana Costa' }, expect.anything()),
    )
    await waitFor(() => expect(onSessionEnded).toHaveBeenCalledTimes(calls))
  })

  it('não envia senhas novas diferentes entre si', async () => {
    renderPage()
    await userEvent.type(await screen.findByLabelText(/Senha atual/), 'antiga-123')
    await userEvent.type(screen.getByLabelText(/^Nova senha/), 'nova-senha-1')
    await userEvent.type(screen.getByLabelText(/Repita a nova senha/), 'nova-senha-2')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar nova senha' }))

    expect(screen.getByRole('alert')).toHaveTextContent('não são iguais')
    expect(put).not.toHaveBeenCalled()
  })
})
