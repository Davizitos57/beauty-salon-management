import { describe, expect, it } from 'vitest'
import type { Service } from '@/interfaces/Service'
import {
  addMinutes,
  buildSchedule,
  buildSequentialItems,
  summarizeSelection,
} from './sequentialItems'

const service = (id: string, duration: number, price: number): Service => ({
  id,
  name: `Serviço ${id}`,
  category: 'HAIR',
  description: '',
  observations: '',
  price,
  duration,
  popular: false,
  active: true,
})

const corte = service('corte', 60, 90)
const manicure = service('manicure', 45, 70)
const sobrancelha = service('sobrancelha', 30, 45)

describe('addMinutes', () => {
  it('aceita HH:mm e HH:mm:ss e devolve HH:mm', () => {
    expect(addMinutes('09:00', 45)).toBe('09:45')
    expect(addMinutes('09:00:00', 75)).toBe('10:15')
    expect(addMinutes('09:30:00', 0)).toBe('09:30')
  })
})

describe('buildSchedule / buildSequentialItems', () => {
  it('encadeia os serviços na ordem escolhida', () => {
    expect(buildSchedule([corte, manicure, sobrancelha], '09:00:00').map(({ start, end }) => [start, end])).toEqual([
      ['09:00', '10:00'],
      ['10:00', '10:45'],
      ['10:45', '11:15'],
    ])
  })

  it('monta os itens do POST sem profissional', () => {
    expect(buildSequentialItems([corte, manicure], '2026-12-02', '14:00')).toEqual([
      { serviceId: 'corte', date: '2026-12-02', startTime: '14:00' },
      { serviceId: 'manicure', date: '2026-12-02', startTime: '15:00' },
    ])
  })

  it('com um serviço só, mantém o horário escolhido', () => {
    expect(buildSequentialItems([corte], '2026-12-02', '09:00:00')).toEqual([
      { serviceId: 'corte', date: '2026-12-02', startTime: '09:00' },
    ])
  })
})

describe('summarizeSelection', () => {
  it('soma duração e preço', () => {
    expect(summarizeSelection([corte, manicure])).toEqual({ count: 2, totalDuration: 105, totalPrice: 160 })
    expect(summarizeSelection([])).toEqual({ count: 0, totalDuration: 0, totalPrice: 0 })
  })
})
