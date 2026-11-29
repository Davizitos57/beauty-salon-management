import { useQuery } from '@tanstack/react-query'
import api from '@/services/api'
import type { DashboardData } from '@/interfaces/Dashboard'

const fetchDashboard = async (): Promise<DashboardData> => {
  const response = await api.get<DashboardData>('/dashboard')
  return response.data
}

export function useDashboard() {
  return useQuery({
    queryKey: ['dashboard-data'],
    queryFn: fetchDashboard,
  })
}
