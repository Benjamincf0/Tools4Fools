package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;

public class ToolConditionEntryDto {

  private Integer toolId;
  private ToolCondition condition;
  private String notes;
  // Only used when processing a return.
  private boolean needsRepair;

  public ToolConditionEntryDto() {
  }

  // Boolean, not boolean: Jackson builds entries through this constructor, and checkouts leave needsRepair out.
  public ToolConditionEntryDto(Integer toolId, ToolCondition condition, String notes, Boolean needsRepair) {
    this.toolId = toolId;
    this.condition = condition;
    this.notes = notes;
    this.needsRepair = Boolean.TRUE.equals(needsRepair);
  }

  public Integer getToolId() {
    return toolId;
  }

  public void setToolId(Integer toolId) {
    this.toolId = toolId;
  }

  public ToolCondition getCondition() {
    return condition;
  }

  public void setCondition(ToolCondition condition) {
    this.condition = condition;
  }

  public String getNotes() {
    return notes;
  }

  public void setNotes(String notes) {
    this.notes = notes;
  }

  public boolean isNeedsRepair() {
    return needsRepair;
  }

  public void setNeedsRepair(boolean needsRepair) {
    this.needsRepair = needsRepair;
  }
}
