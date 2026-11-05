package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;

public class ToolVerificationRequestDto {

  private Integer employeeId;
  private ToolCondition condition;
  private boolean passed;
  private String notes;

  public ToolVerificationRequestDto() {
  }

  public ToolVerificationRequestDto(Integer employeeId, ToolCondition condition, boolean passed, String notes) {
    this.employeeId = employeeId;
    this.condition = condition;
    this.passed = passed;
    this.notes = notes;
  }

  public Integer getEmployeeId() {
    return employeeId;
  }

  public void setEmployeeId(Integer employeeId) {
    this.employeeId = employeeId;
  }

  public ToolCondition getCondition() {
    return condition;
  }

  public void setCondition(ToolCondition condition) {
    this.condition = condition;
  }

  public boolean isPassed() {
    return passed;
  }

  public void setPassed(boolean passed) {
    this.passed = passed;
  }

  public String getNotes() {
    return notes;
  }

  public void setNotes(String notes) {
    this.notes = notes;
  }
}
