import { Appointment, AppointmentRequest } from "@/interfaces/Appointment";
import api from "@/services/api";
import { useMutation, useQueryClient } from "@tanstack/react-query";

const postData = async (data: AppointmentRequest) => {
  const response = await api.post<Appointment>(
    "/appointments",
    data,
  );

  return response.data;
};

export function useAppointmentMutate() {
  const queryClient = useQueryClient();

  const mutate = useMutation({
    mutationFn: postData,

    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["appointments-data"],
      });
      queryClient.invalidateQueries({
        queryKey: ["dashboard-data"],
      });
    },
  });

  return mutate;
}
