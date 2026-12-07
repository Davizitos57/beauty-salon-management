package com.ufop.salao_api.repositories;

import com.ufop.salao_api.entities.BusinessHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;

public interface BusinessHoursRepository extends JpaRepository<BusinessHours, DayOfWeek> {
}