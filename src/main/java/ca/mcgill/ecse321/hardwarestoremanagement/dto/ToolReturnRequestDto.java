package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class ToolReturnRequestDto {

  private Date dateReturned;
  private List<ToolConditionEntryDto> tools = new ArrayList<>();

  public ToolReturnRequestDto() {
  }

  public ToolReturnRequestDto(Date dateReturned, List<ToolConditionEntryDto> tools) {
    this.dateReturned = dateReturned;
    this.tools = tools;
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
