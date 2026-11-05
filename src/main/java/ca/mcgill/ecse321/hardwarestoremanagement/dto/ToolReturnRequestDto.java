package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class ToolReturnRequestDto {

  private Integer employeeId;
  private Date dateReturned;
  private List<ToolConditionEntryDto> tools = new ArrayList<>();

  public ToolReturnRequestDto() {
  }

  public ToolReturnRequestDto(Integer employeeId, Date dateReturned, List<ToolConditionEntryDto> tools) {
    this.employeeId = employeeId;
    this.dateReturned = dateReturned;
    this.tools = tools;
  }

  public Integer getEmployeeId() {
    return employeeId;
  }

  public void setEmployeeId(Integer employeeId) {
    this.employeeId = employeeId;
  }

  public Date getDateReturned() {
    return dateReturned;
  }

  public void setDateReturned(Date dateReturned) {
    this.dateReturned = dateReturned;
  }

  public List<ToolConditionEntryDto> getTools() {
    return tools;
  }

  public void setTools(List<ToolConditionEntryDto> tools) {
    this.tools = tools;
  }
}
