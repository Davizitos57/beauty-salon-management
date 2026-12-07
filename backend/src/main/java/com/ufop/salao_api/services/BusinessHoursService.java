package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.businesshours.BusinessHoursResponse;
import com.ufop.salao_api.controllers.payloads.businesshours.BusinessHoursUpdateRequest;
import com.ufop.salao_api.entities.BusinessHours;
import com.ufop.salao_api.repositories.BusinessHoursRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BusinessHoursService {

    private final BusinessHoursRepository businessHoursRepository;

    public BusinessHoursService(BusinessHoursRepository businessHoursRepository) {
        this.businessHoursRepository = businessHoursRepository;
    }

    @Transactional(readOnly = true)
    public List<BusinessHoursResponse> listar() {

        Map<DayOfWeek, BusinessHours> horarios = new EnumMap<>(DayOfWeek.class);

        businessHoursRepository.findAll().forEach(
            horario -> horarios.put(horario.getDayOfWeek(), horario)
        );

        return Arrays.stream(DayOfWeek.values())
                .map(dia -> {
                    BusinessHours horario = horarios.get(dia);

                    if (horario == null) {
                        return new BusinessHoursResponse(dia, false, null, null
                        );
                    }

                    return toResponse(horario);
                })
                .toList();
    }

    @Transactional
    public List<BusinessHoursResponse> atualizar(BusinessHoursUpdateRequest request) {
        validar(request);

        List<BusinessHours> horarios = request.days()
                .stream()
                .map(dia -> {

                    BusinessHours horario = businessHoursRepository
                            .findById(dia.dayOfWeek())
                            .orElseGet(BusinessHours::new);

                    horario.setDayOfWeek(dia.dayOfWeek());
                    horario.setOpen(dia.open());

                    horario.setStartTime(
                            dia.open() ? dia.startTime() : null
                    );

                    horario.setEndTime(
                            dia.open() ? dia.endTime() : null
                    );

                    return horario;
                })
                .toList();

        return businessHoursRepository.saveAll(horarios)
                .stream()
                .sorted((a, b) ->
                        a.getDayOfWeek().compareTo(b.getDayOfWeek()))
                .map(BusinessHoursService::toResponse)
                .toList();
    }

    private void validar(BusinessHoursUpdateRequest request) {

        if (request == null || request.days() == null || request.days().size() != 7) {
            throw new IllegalArgumentException("Informe os horários dos sete dias da semana.");
        }

        Set<DayOfWeek> diasInformados =
                EnumSet.noneOf(DayOfWeek.class);

        for (BusinessHoursUpdateRequest.Day dia : request.days()) {

            if (dia == null || dia.dayOfWeek() == null || dia.open() == null) {
                throw new IllegalArgumentException("Dia da semana e estado de funcionamento são obrigatórios."
                );
            }

            if (!diasInformados.add(dia.dayOfWeek())) {
                throw new IllegalArgumentException("Não é permitido informar dias duplicados."
                );
            }

            if (!dia.open()) {
                continue;
            }

            if (dia.startTime() == null || dia.endTime() == null) {
                throw new IllegalArgumentException("Dias abertos devem possuir horário de abertura e fechamento.");
            }

            if (!dia.startTime().isBefore(dia.endTime())) {
                throw new IllegalArgumentException("O horário de abertura deve ser anterior ao fechamento.");
            }
        }
    }

    private static BusinessHoursResponse toResponse(BusinessHours horario) {
        return new BusinessHoursResponse(horario.getDayOfWeek(), horario.isOpen(), horario.getStartTime(), horario.getEndTime()
        );
    }
}