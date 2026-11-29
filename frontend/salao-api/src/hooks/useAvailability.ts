import { AvailabilityResponse } from "@/interfaces/AvailabilityResponse";
import api from "@/services/api";
import { useQuery } from "@tanstack/react-query";

export const getAvailability = async (
  serviceIds: string[],
  date: string,
  professionalId?: string,
): Promise<AvailabilityResponse> => {
  const response = await api.get<AvailabilityResponse>("/appointments/availability", {
    params:
      serviceIds.length === 1
        ? { serviceId: serviceIds[0], date, professionalId: professionalId || undefined }
        : // vários serviços: o backend calcula a sequência inteira (o 2º começa quando o 1º termina)
          { serviceIds, date },
    // serviceIds=a&serviceIds=b (e não serviceIds[]=a)
    paramsSerializer: { indexes: null },
  });
  return response.data;
};

/**
 * Horários de início livres para um ou mais serviços feitos em sequência no dia.
 * `professionalId` só vale com um serviço.
 */
export const useAvailability = (
  serviceId: string | string[],
  date: string,
  professionalId?: string,
) => {
  const serviceIds = (Array.isArray(serviceId) ? serviceId : [serviceId]).filter(Boolean);

  const query = useQuery({
    queryFn: () => getAvailability(serviceIds, date, professionalId),
    queryKey: ["availability-data", serviceIds, date, professionalId ?? null],
    enabled: !!(date.trim() && serviceIds.length > 0),
    refetchOnWindowFocus: false,
  });

  return {
    ...query,
    data: query.data,
  };
};
