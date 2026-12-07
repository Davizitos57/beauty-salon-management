import { describe, expect, it } from 'vitest'
import type { InternalAxiosRequestConfig } from 'axios'
import api from './api'

const sent: InternalAxiosRequestConfig[] = []

api.defaults.adapter = async (config) => {
  sent.push(config)
  const data = config.url === '/csrf' ? { token: 'abc', headerName: 'X-CSRF-TOKEN' } : {}
  return { data, status: 200, statusText: 'OK', headers: {}, config }
}

describe('token CSRF', () => {
  it('é anexado a alterações que não o informam', async () => {
    sent.length = 0
    await api.patch('/appointments/a1/status', { status: 'CONFIRMED' })

    expect(sent.map((c) => c.url)).toEqual(['/csrf', '/appointments/a1/status'])
    expect(sent[1].headers['X-CSRF-TOKEN']).toBe('abc')
  })

  it('não é buscado em leituras nem repetido quando já informado', async () => {
    sent.length = 0
    await api.get('/services')
    await api.put('/business-hours', {}, { headers: { 'X-CSRF-TOKEN': 'meu' } })

    expect(sent.map((c) => c.url)).toEqual(['/services', '/business-hours'])
    expect(sent[1].headers['X-CSRF-TOKEN']).toBe('meu')
  })
})
