import { describe, it, expect } from 'vitest'
import { getApiErrorMessage } from './apiError'

const axiosError = (data: unknown) =>
  Object.assign(new Error('x'), { isAxiosError: true, response: { data } })

describe('getApiErrorMessage', () => {
  it('usa o detail do ProblemDetail', () => {
    expect(getApiErrorMessage(axiosError({ detail: 'Horário ocupado' }))).toBe('Horário ocupado')
  })

  it('cai no texto genérico sem detail ou fora do axios', () => {
    expect(getApiErrorMessage(axiosError({}), 'padrão')).toBe('padrão')
    expect(getApiErrorMessage(new Error('x'), 'padrão')).toBe('padrão')
  })
})
