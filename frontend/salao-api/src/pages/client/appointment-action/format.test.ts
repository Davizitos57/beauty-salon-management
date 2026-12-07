import { describe, expect, it } from 'vitest'
import {
  actionCopy,
  errorMessage,
  formatDate,
  formatDateTime,
  formatTime,
  statusLabel,
} from './format'

describe('formatDate', () => {
  it('formata data com dia da semana', () => {
    expect(formatDate('2026-11-27')).toBe('sexta-feira, 27/11/2026')
  })
  it('não desloca o dia por fuso horário', () => {
    expect(formatDate('2026-01-01')).toBe('quinta-feira, 01/01/2026')
  })
})

describe('formatTime', () => {
  it('remove os segundos', () => {
    expect(formatTime('14:30:00')).toBe('14:30')
  })
  it('mantém HH:mm', () => {
    expect(formatTime('09:05')).toBe('09:05')
  })
})

describe('formatDateTime', () => {
  it('converte o instante para America/Sao_Paulo', () => {
    expect(formatDateTime('2026-11-27T02:30:00Z')).toBe('26/11/2026 às 23:30')
  })
})

describe('statusLabel', () => {
  it('traduz o status', () => {
    expect(statusLabel('DENIED')).toBe('Cancelado')
    expect(statusLabel('SCHEDULED')).toBe('Agendado')
  })
})

describe('actionCopy', () => {
  it('define o tom de cada ação', () => {
    expect(actionCopy('CANCEL').tone).toBe('danger')
    expect(actionCopy('CONFIRM').tone).toBe('primary')
  })
  it('define o rótulo de confirmação', () => {
    expect(actionCopy('CONFIRM').confirmLabel).toBe('Sim, confirmar presença')
  })
})

describe('errorMessage', () => {
  it('usa o detalhe do backend quando informado', () => {
    expect(errorMessage('EXPIRED', 'Este link expirou.')).toEqual({
      title: 'Link expirado',
      description: 'Este link expirou.',
    })
  })
  it('usa texto padrão para rede', () => {
    expect(errorMessage('NETWORK').description).toBe('Verifique sua conexão e tente novamente.')
  })
  it('link desatualizado manda usar o e-mail de alteração de horário', () => {
    const { title, description } = errorMessage(
      'STALE',
      'Este link não é mais válido porque o agendamento foi alterado.',
    )

    expect(title).toBe('Link desatualizado')
    expect(description).toContain('o agendamento foi alterado.')
    expect(description).toContain('use os botões dele')
  })
  it('usa texto padrão para os demais', () => {
    expect(errorMessage('STALE').description).toBe(
      'Entre em contato com o salão informando o código da reserva.',
    )
  })
})
