import { Service } from "@/interfaces/Service";
import api from "@/services/api";
import { useQuery } from "@tanstack/react-query";
import { AxiosPromise } from "axios"

const fetchData = async (): AxiosPromise<Service[]> => {
    const response = api.get('/services');
    return response;
}

export const useService = (services: []) => {
    const query = useQuery({
        queryFn: fetchData,
        queryKey: ['service-data'],
    })

    return {
        ...query,
        services: query.data?.data ?? services
    };

}
