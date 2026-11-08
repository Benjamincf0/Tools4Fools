package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record WorkshopRequestDto(LocalDate startDate, LocalDate endDate, LocalTime startTime, LocalTime endTime,
        int capacity, double price, int instructorId, int toolTypeId) {
}
