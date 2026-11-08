package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;

public record ToolResponseDto(int id, int typeId, String toolTypeName, String serialNumber, ToolStatus status,
    ToolCondition condition) {
  public ToolResponseDto(Tool t) {
    this(t.getId(), t.getType().getId(), t.getType().getName(), t.getSerialNumber(), t.getStatus(), t.getCondition());
  }
}
