import { AvailabilityResponse } from "@/interfaces/AvailabilityResponse";
import api from "@/services/api";
import { useQuery } from "@tanstack/react-query";

export const getRescheduleAvailability = async (
  appointmentId: string,
  date: string,
): Promise<AvailabilityResponse> => {
  const response = await api.get<AvailabilityResponse>(
    `/appointments/${appointmentId}/reschedule-availability`,
    { params: { date } },
  );
  return response.data;
};

/**
 * Horários de início em que o agendamento inteiro (todos os serviços, mantendo a distância entre eles)
 * pode ser remarcado no dia. Usa a mesma regra do `PATCH /appointments/{id}/reschedule`.
 */
export const useRescheduleAvailability = (appointmentId: string, date: string) => {
  return useQuery({
    queryFn: () => getRescheduleAvailability(appointmentId, date),
    // sob o prefixo invalidado depois de criar/remarcar
    queryKey: ["availability-data", "reschedule", appointmentId, date],
    enabled: !!(appointmentId && date.trim()),
    refetchOnWindowFocus: false,
  });
};
