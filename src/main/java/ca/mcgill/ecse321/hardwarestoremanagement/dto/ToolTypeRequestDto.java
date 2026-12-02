package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;

/**
 * category and description are optional. When creating, leaving them out means OTHER and no description; when
 * updating, it keeps the current values. A blank description removes the current one.
 */
public record ToolTypeRequestDto(
        String name, double dailyRate, boolean requiresCertification, ToolCategory category, String description) {
    public ToolTypeRequestDto(String name, double dailyRate, boolean requiresCertification) {
        this(name, dailyRate, requiresCertification, null, null);
    }
}
