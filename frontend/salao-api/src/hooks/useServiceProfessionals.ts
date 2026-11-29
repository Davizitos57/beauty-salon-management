import { useQuery } from '@tanstack/react-query'
import api from '@/services/api'
import type { ProfessionalSummary } from '@/interfaces/ProfessionalSummary'

const fetchProfessionals = async (serviceId: string): Promise<ProfessionalSummary[]> => {
  const response = await api.get<ProfessionalSummary[]>(`/services/${serviceId}/professionals`)
  return response.data
}

/** Profissionais ativos habilitados para o serviço. */
export function useServiceProfessionals(serviceId: string) {
  return useQuery({
    queryKey: ['service-professionals', serviceId],
    queryFn: () => fetchProfessionals(serviceId),
    enabled: !!serviceId,
  })
}
