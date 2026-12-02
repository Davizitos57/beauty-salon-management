import type { Service } from '@/interfaces/Service'
import api from './api'
import { getCsrfToken } from './auth'

export type CreateServicePayload = Pick<
  Service,
  | 'name'
  | 'description'
  | 'observations'
  | 'price'
  | 'duration'
  | 'category'
  | 'popular'
>

export async function createService(payload: CreateServicePayload): Promise<Service> {
  const csrf = await getCsrfToken()

  const response = await api.post<Service>(
    '/services',
    payload,
    {
      headers: {
        [csrf.headerName]: csrf.token,
      },
    }
  )

  return response.data
}

export async function updateService(serviceId: string, payload: CreateServicePayload): Promise<Service> {
  const csrf = await getCsrfToken()

  const response = await api.put<Service>(
    `/services/${serviceId}`,
    payload,
    {
      headers: {
        [csrf.headerName]: csrf.token,
      },
    }
  )
  return response.data
}

export async function changeServiceStatus(serviceId: string, active: boolean): Promise<Service> {
  const csrf = await getCsrfToken()

  const response = await api.patch<Service>(
    `/services/${serviceId}/status`,
    { active },
    {
      headers: {
        [csrf.headerName]: csrf.token,
      },
    }
  )

  return response.data
}