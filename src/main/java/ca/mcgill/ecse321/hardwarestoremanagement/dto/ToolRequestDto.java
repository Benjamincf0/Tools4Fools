package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;

public record ToolRequestDto(int typeId, String serialNumber, ToolStatus status, ToolCondition condition) {
}
