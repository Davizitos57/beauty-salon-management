import type { AppointmentCreated, AppointmentCreateRequest } from "@/interfaces/Appointment";
import api from "@/services/api";
import { useMutation, useQueryClient } from "@tanstack/react-query";

const postData = async (data: AppointmentCreateRequest) => {
  const response = await api.post<AppointmentCreated>("/appointments", data);

  return response.data;
};

export function useAppointmentMutate() {
  const queryClient = useQueryClient();

  const mutate = useMutation({
    mutationFn: postData,

    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["agenda"] });
      void queryClient.invalidateQueries({ queryKey: ["dashboard-data"] });
      // o horário usado deixa de estar livre
      void queryClient.invalidateQueries({ queryKey: ["availability-data"] });
    },
  });

  return mutate;
}
