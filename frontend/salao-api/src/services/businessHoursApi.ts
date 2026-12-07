import api from '@/services/api'
import { getCsrfToken } from '@/services/auth'
import type { BusinessHours, BusinessHoursUpdateRequest } from '@/interfaces/BusinessHours'

export async function fetchBusinessHours(): Promise<BusinessHours[]> {
  const { data } = await api.get<BusinessHours[]>('/business-hours')
  return data
}

export async function updateBusinessHours(days: BusinessHours[]): Promise<BusinessHours[]> {
  const csrf = await getCsrfToken()
  const payload: BusinessHoursUpdateRequest = { days }

  const { data } = await api.put<BusinessHours[]>('/business-hours', payload, {
    headers: { [csrf.headerName]: csrf.token },
  })

  return data
}
