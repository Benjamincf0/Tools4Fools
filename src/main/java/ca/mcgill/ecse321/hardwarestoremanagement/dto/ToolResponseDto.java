package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import com.fasterxml.jackson.annotation.JsonCreator;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;

public class ToolResponseDto {

  private int id;
  private String serialNumber;
  private String toolTypeName;
  private Tool.ToolStatus status;
  private ToolCondition condition;

  // Without this, Jackson builds the DTO through its entity constructor when reading JSON.
  @JsonCreator
  public ToolResponseDto() {
  }

  public ToolResponseDto(Tool tool) {
    this.id = tool.getId();
    this.serialNumber = tool.getSerialNumber();
    this.toolTypeName = tool.getType().getName();
    this.status = tool.getStatus();
    this.condition = tool.getCondition();
  }

  public int getId() {
    return id;
  }

  public String getSerialNumber() {
    return serialNumber;
  }

  public String getToolTypeName() {
    return toolTypeName;
  }

  public Tool.ToolStatus getStatus() {
    return status;
  }

  public ToolCondition getCondition() {
    return condition;
  }
}
