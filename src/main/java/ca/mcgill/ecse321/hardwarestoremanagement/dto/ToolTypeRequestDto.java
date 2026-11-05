package ca.mcgill.ecse321.hardwarestoremanagement.dto;


public record ToolTypeRequestDto(String name, double dailyRate, boolean requiresCertification) {
}
