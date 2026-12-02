import { useQuery } from '@tanstack/react-query'
import type { Service } from '@/interfaces/Service'
import api from '@/services/api'

export function useAdminServices(isAdminLoggedIn: boolean) {
  return useQuery<Service[]>({
    queryKey: ['services', 'admin'],

    queryFn: async () => {
      const response = await api.get<Service[]>('/services/admin')
      return response.data
    },

    enabled: isAdminLoggedIn,
    retry: false,
  })
}