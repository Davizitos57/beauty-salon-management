import { describe, it, expect, vi, beforeEach } from 'vitest'
import { AxiosError, type AxiosResponse } from 'axios'
import api from '@/services/api'
import {
  fetchActionPreview,
  executeAction,
  getActionError,
} from '@/services/appointmentActionApi'

vi.mock('@/services/api', () => ({
  default: { get: vi.fn(), post: vi.fn() },
}))

const makeError = (response?: unknown) =>
  new AxiosError('msg', undefined, undefined, undefined, response as AxiosResponse)

describe('appointmentActionApi', () => {
  beforeEach(() => vi.clearAllMocks())

  it('fetchActionPreview chama o GET e devolve data', async () => {
    vi.mocked(api.get).mockResolvedValue({ data: { reservationCode: 'AGD-1' } })
    const result = await fetchActionPreview('abc')
    expect(api.get).toHaveBeenCalledWith('/appointments/actions/preview', {
      params: { token: 'abc' },
    })
    expect(result).toEqual({ reservationCode: 'AGD-1' })
  })

  it('executeAction chama o POST e devolve data', async () => {
    vi.mocked(api.post).mockResolvedValue({ data: { status: 'CONFIRMED' } })
    const result = await executeAction('abc')
    expect(api.post).toHaveBeenCalledWith('/appointments/actions', { token: 'abc' })
    expect(result).toEqual({ status: 'CONFIRMED' })
  })

  it('getActionError usa code e detail do backend', () => {
    const err = makeError({ status: 410, data: { code: 'EXPIRED', detail: 'Este link expirou.' } })
    expect(getActionError(err)).toEqual({ code: 'EXPIRED', detail: 'Este link expirou.' })
  })

  it('getActionError sem response e NETWORK', () => {
    expect(getActionError(makeError())).toEqual({ code: 'NETWORK' })
  })

  it('getActionError com code desconhecido e UNKNOWN', () => {
    expect(getActionError(makeError({ status: 500, data: { code: 'OUTRO' } })).code).toBe('UNKNOWN')
  })

  it('getActionError nao aceita NETWORK/UNKNOWN vindos do servidor', () => {
    expect(getActionError(makeError({ status: 500, data: { code: 'NETWORK' } })).code).toBe('UNKNOWN')
  })

  it('getActionError tolera data nao objeto', () => {
    expect(getActionError(makeError({ status: 502, data: '<html>' }))).toEqual({ code: 'UNKNOWN' })
    expect(getActionError(makeError({ status: 500, data: undefined }))).toEqual({ code: 'UNKNOWN' })
    expect(getActionError(makeError({ status: 500, data: null }))).toEqual({ code: 'UNKNOWN' })
  })

  it('getActionError com erro generico e UNKNOWN', () => {
    expect(getActionError(new Error('x'))).toEqual({ code: 'UNKNOWN' })
  })
})
