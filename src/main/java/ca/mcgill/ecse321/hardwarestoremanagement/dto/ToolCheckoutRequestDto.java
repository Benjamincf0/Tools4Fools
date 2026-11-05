package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class ToolCheckoutRequestDto {

  private Integer employeeId;
  private Date datePickedUp;
  private List<ToolConditionEntryDto> tools = new ArrayList<>();

  public ToolCheckoutRequestDto() {
  }

  public ToolCheckoutRequestDto(Integer employeeId, Date datePickedUp, List<ToolConditionEntryDto> tools) {
    this.employeeId = employeeId;
    this.datePickedUp = datePickedUp;
    this.tools = tools;
  }

  public Integer getEmployeeId() {
    return employeeId;
  }

  public void setEmployeeId(Integer employeeId) {
    this.employeeId = employeeId;
  }

  public Date getDatePickedUp() {
    return datePickedUp;
  }

  public void setDatePickedUp(Date datePickedUp) {
    this.datePickedUp = datePickedUp;
  }

  public List<ToolConditionEntryDto> getTools() {
    return tools;
  }

  public void setTools(List<ToolConditionEntryDto> tools) {
    this.tools = tools;
  }
}
