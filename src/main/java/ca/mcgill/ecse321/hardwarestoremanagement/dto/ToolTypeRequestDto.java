package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;

/** category is optional: OTHER when creating, unchanged when updating. */
public record ToolTypeRequestDto(String name, double dailyRate, boolean requiresCertification, ToolCategory category) {
    public ToolTypeRequestDto(String name, double dailyRate, boolean requiresCertification) {
        this(name, dailyRate, requiresCertification, null);
    }
}
