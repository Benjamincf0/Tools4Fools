package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;

public class RentalResponseDto {

  /** Where a rental is in its lifecycle, derived from its pickup and return dates. */
  public enum Status { AWAITING_PICKUP, CHECKED_OUT, RETURNED }

  private int id;
  private Date startDate;
  private Date endDate;
  private Date datePickedUp;
  private Date dateReturned;
  private boolean returned;
  private Status status;
  private String customerUsername;
  private List<ToolResponseDto> tools;

  // Without this, Jackson builds the DTO through its entity constructor when reading JSON.
  @JsonCreator
  public RentalResponseDto() {
  }

  public RentalResponseDto(Rental rental, List<Tool> tools) {
    this(rental, tools, null);
  }

  public RentalResponseDto(Rental rental, List<Tool> tools, String customerUsername) {
    this.id = rental.getId();
    this.startDate = rental.getStartDate();
    this.endDate = rental.getEndDate();
    this.datePickedUp = rental.getDatePickedUp();
    this.dateReturned = rental.getDateReturned();
    this.returned = rental.getDateReturned() != null;
    this.status = statusOf(rental);
    this.customerUsername = customerUsername;
    this.tools = tools.stream().map(ToolResponseDto::new).toList();
  }

  public static Status statusOf(Rental rental) {
    if (rental.getDateReturned() != null) {
      return Status.RETURNED;
    }
    return rental.getDatePickedUp() == null ? Status.AWAITING_PICKUP : Status.CHECKED_OUT;
  }

  public int getId() {
    return id;
  }

  public Date getStartDate() {
    return startDate;
  }

  public Date getEndDate() {
    return endDate;
  }

  public Date getDatePickedUp() {
    return datePickedUp;
  }

  public Date getDateReturned() {
    return dateReturned;
  }

  public boolean isReturned() {
    return returned;
  }

  public Status getStatus() {
    return status;
  }

  public String getCustomerUsername() {
    return customerUsername;
  }

  public List<ToolResponseDto> getTools() {
    return tools;
  }
}
