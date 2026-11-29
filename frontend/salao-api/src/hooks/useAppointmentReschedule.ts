import { useMutation, useQueryClient } from '@tanstack/react-query'
import api from '@/services/api'
import type { AppointmentCreated, AppointmentRescheduleRequest } from '@/interfaces/Appointment'

interface RescheduleParams extends AppointmentRescheduleRequest {
  id: string
}

const patchReschedule = async ({ id, ...body }: RescheduleParams) => {
  const response = await api.patch<AppointmentCreated>(`/appointments/${id}/reschedule`, body)
  return response.data
}

export function useAppointmentReschedule() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: patchReschedule,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['agenda'] })
      void queryClient.invalidateQueries({ queryKey: ['dashboard-data'] })
      void queryClient.invalidateQueries({ queryKey: ['availability-data'] })
    },
  })
}
