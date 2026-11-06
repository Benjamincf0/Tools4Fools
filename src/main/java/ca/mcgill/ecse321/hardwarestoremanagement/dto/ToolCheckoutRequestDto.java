package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class ToolCheckoutRequestDto {

  private Date datePickedUp;
  private List<ToolConditionEntryDto> tools = new ArrayList<>();

  public ToolCheckoutRequestDto() {
  }

  public ToolCheckoutRequestDto(Date datePickedUp, List<ToolConditionEntryDto> tools) {
    this.datePickedUp = datePickedUp;
    this.tools = tools;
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
