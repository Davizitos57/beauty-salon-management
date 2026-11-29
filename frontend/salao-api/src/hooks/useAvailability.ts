import { AvailabilityResponse } from "@/interfaces/AvailabilityResponse";
import api from "@/services/api";
import { useQuery } from "@tanstack/react-query";

const getData = async (
  serviceId: string,
  date: string,
  professionalId?: string,
): Promise<AvailabilityResponse> => {
  const response = await api.get<AvailabilityResponse>("/appointments/availability", {
    params: {
      serviceId,
      date,
      professionalId: professionalId || undefined,
    },
  });
  return response.data;
};

/** Horários livres do serviço no dia; com `professionalId`, só os desse profissional. */
export const useAvailability = (
  serviceId: string,
  date: string,
  professionalId?: string,
) => {
  const query = useQuery({
    queryFn: () => getData(serviceId, date, professionalId),
    queryKey: ["availability-data", serviceId, date, professionalId ?? null],
    enabled: !!(date.trim() && serviceId),
    refetchOnWindowFocus: false,
  });

  return {
    ...query,
    data: query.data,
  };
};
