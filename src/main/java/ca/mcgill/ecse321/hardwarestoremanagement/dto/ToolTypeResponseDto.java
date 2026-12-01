package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

public record ToolTypeResponseDto(
        int id, String name, double dailyRate, boolean requiresCertification, ToolCategory category, String imageLocation) {
    public ToolTypeResponseDto(ToolType t) {
        this(t.getId(), t.getName(), t.getDailyRate(), t.getRequiresCertification(), t.getCategory(), t.getImageLocation());
    }
}
