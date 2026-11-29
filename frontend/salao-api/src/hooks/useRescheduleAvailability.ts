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

export const useRescheduleAvailability = (appointmentId: string, date: string) => {
  return useQuery({
    queryFn: () => getRescheduleAvailability(appointmentId, date),
    queryKey: ["availability-data", "reschedule", appointmentId, date],
    enabled: !!(appointmentId && date.trim()),
    refetchOnWindowFocus: false,
  });
};
