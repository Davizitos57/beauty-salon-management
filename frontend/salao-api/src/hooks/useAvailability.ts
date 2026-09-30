import { AvailabilityResponse } from "@/interfaces/AvailabilityResponse";
import api from "@/services/api";
import { useQuery } from "@tanstack/react-query";
import { AxiosPromise } from "axios";

const getData = async (
  serviceId: string,
  date: string,
): AxiosPromise<AvailabilityResponse> => {
  const response = api.get("/appointments/availability", {
    params: {
      serviceId,
      date,
    },
  });
  return response;
};

export const useAvailability = (serviceId: string, date: string) => {
  const query = useQuery({
    queryFn: () => getData(serviceId, date),
    queryKey: ["availability-data", serviceId, date],
    enabled: !!(date.trim() && serviceId),
    refetchOnWindowFocus: false,
    refetchOnMount: false,
  });

  return {
    ...query,
    data: query.data?.data,
  };
};
