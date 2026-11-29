import type { AppointmentItemCreateRequest } from '@/interfaces/Appointment'
import type { Service } from '@/interfaces/Service'

/** Mesmo limite do backend (`MAX_SERVICES_PER_APPOINTMENT`). */
export const MAX_SERVICES = 5

const MINUTES_PER_DAY = 24 * 60

/** Soma minutos a "HH:mm" ou "HH:mm:ss" e devolve "HH:mm". */
export function addMinutes(time: string, minutes: number): string {
  const [h, m] = time.split(':').map(Number)
  const total = (h * 60 + m + minutes) % MINUTES_PER_DAY
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`
}

export interface SequentialSlot {
  service: Service
  /** "HH:mm" */
  start: string
  end: string
}

/** Cronograma dos serviços feitos um logo após o outro, a partir de `startTime`. */
export function buildSchedule(services: Service[], startTime: string): SequentialSlot[] {
  let cursor = addMinutes(startTime, 0)
  return services.map((service) => {
    const slot = { service, start: cursor, end: addMinutes(cursor, service.duration) }
    cursor = slot.end
    return slot
  })
}

/** Itens do `POST /appointments`: cada serviço começa quando o anterior termina. */
export function buildSequentialItems(
  services: Service[],
  date: string,
  startTime: string,
): AppointmentItemCreateRequest[] {
  // sem professionalId: o backend escolhe o primeiro profissional livre de cada serviço
  return buildSchedule(services, startTime).map(({ service, start }) => ({
    serviceId: service.id,
    date,
    startTime: start,
  }))
}

export function summarizeSelection(services: Service[]) {
  return {
    count: services.length,
    totalDuration: services.reduce((sum, s) => sum + s.duration, 0),
    totalPrice: services.reduce((sum, s) => sum + s.price, 0),
  }
}
