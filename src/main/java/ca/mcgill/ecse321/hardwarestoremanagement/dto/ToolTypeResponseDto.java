package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

/**
 * imageName is the uploaded image's file name, e.g. "drill.png", or null if none was uploaded. The image
 * itself is served at GET /tool-types/{id}/image. description is plain text that can contain newlines, or null
 * if there is none.
 */
public record ToolTypeResponseDto(
        int id, String name, double dailyRate, boolean requiresCertification, ToolCategory category, String imageName,
        String description) {
    public ToolTypeResponseDto(ToolType t) {
        this(t.getId(), t.getName(), t.getDailyRate(), t.getRequiresCertification(), t.getCategory(),
                fileName(t.getImageLocation()), t.getDescription());
    }

    private static String fileName(String location) {
        return location == null ? null : location.substring(location.lastIndexOf('/') + 1);
    }
}
