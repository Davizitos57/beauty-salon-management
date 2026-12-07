import api from '@/services/api'
import type { BusinessHours, BusinessHoursUpdateRequest } from '@/interfaces/BusinessHours'

interface CsrfToken {
  headerName: string
  token: string
}

export async function fetchBusinessHours(): Promise<BusinessHours[]> {
  const { data } = await api.get<BusinessHours[]>('/business-hours', { withCredentials: true })
  return data
}

export async function updateBusinessHours(days: BusinessHours[]): Promise<BusinessHours[]> {
  const { data: csrf } = await api.get<CsrfToken>('/csrf', { withCredentials: true })
  const payload: BusinessHoursUpdateRequest = { days }
  const { data } = await api.put<BusinessHours[]>('/business-hours', payload, {
    withCredentials: true,
    headers: { [csrf.headerName]: csrf.token },
  })
  return data
}