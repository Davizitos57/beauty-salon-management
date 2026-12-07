import { describe, it, expect } from 'vitest'
import { toBackendStatus, toFrontStatus } from './appointmentStatus'

describe('toFrontStatus', () => {
  it.each([
    ['SCHEDULED', 'agendado'],
    ['PENDING_CONFIRMATION', 'pendente_confirmacao'],
    ['CONFIRMED', 'confirmado'],
    ['CONCLUDED', 'concluido'],
    ['DENIED', 'cancelado'],
    ['RESCHEDULED', 'reagendado'],
  ] as const)('%s vira %s', (backend, front) => {
    expect(toFrontStatus(backend)).toBe(front)
  })
})

describe('toBackendStatus', () => {
  it.each([
    ['agendado', 'SCHEDULED'],
    ['pendente_confirmacao', 'PENDING_CONFIRMATION'],
    ['confirmado', 'CONFIRMED'],
    ['concluido', 'CONCLUDED'],
    ['cancelado', 'DENIED'],
    ['reagendado', 'RESCHEDULED'],
  ] as const)('%s vira %s', (front, backend) => {
    expect(toBackendStatus(front)).toBe(backend)
  })
})
