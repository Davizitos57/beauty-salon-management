export interface AvailabilityResponse {
    date: string,
    /** primeiro serviço (compatibilidade) */
    serviceId: string,
    /** duração total da sequência de serviços */
    durationMinutes: number,
    availableTimes: string[],
    /** serviços considerados, na ordem em que serão feitos */
    serviceIds?: string[]
}
