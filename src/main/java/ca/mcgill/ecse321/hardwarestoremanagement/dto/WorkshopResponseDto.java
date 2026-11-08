package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;

public record WorkshopResponseDto(int id, LocalDate startDate, LocalDate endDate, LocalTime startTime,
        LocalTime endTime, int capacity, double price, int instructorId, int toolTypeId, String toolTypeName) {
    public WorkshopResponseDto(Workshop w) {
        this(w.getId(), w.getStartDate().toLocalDate(), w.getEndDate().toLocalDate(), w.getStartTime().toLocalTime(),
                w.getEndTime().toLocalTime(), w.getCapacity(), w.getPrice(), w.getTeacher().getId(),
                w.getTeaches().getId(), w.getTeaches().getName());
    }
}
