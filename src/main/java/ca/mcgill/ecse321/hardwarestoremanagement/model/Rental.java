/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;

// line 93 "model.ump"
// line 217 "model.ump"
@Entity
public class Rental extends Service
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Rental Attributes
  private Date datePickedUp;
  private Date dateReturned;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Rental(Date aStartDate, Date aEndDate, ToolNote aToolNote, Date aDatePickedUp, Date aDateReturned)
  {
    super(aStartDate, aEndDate, aToolNote);
    datePickedUp = aDatePickedUp;
    dateReturned = aDateReturned;
  }

  public Rental() {}

  //------------------------
  // INTERFACE
  //------------------------

  public boolean setDatePickedUp(Date aDatePickedUp)
  {
    boolean wasSet = false;
    datePickedUp = aDatePickedUp;
    wasSet = true;
    return wasSet;
  }

  public boolean setDateReturned(Date aDateReturned)
  {
    boolean wasSet = false;
    dateReturned = aDateReturned;
    wasSet = true;
    return wasSet;
  }

  public Date getDatePickedUp()
  {
    return datePickedUp;
  }

  public Date getDateReturned()
  {
    return dateReturned;
  }

  public void delete()
  {
    super.delete();
  }


  public String toString()
  {
    return super.toString() + "["+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "datePickedUp" + "=" + (getDatePickedUp() != null ? !getDatePickedUp().equals(this)  ? getDatePickedUp().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "dateReturned" + "=" + (getDateReturned() != null ? !getDateReturned().equals(this)  ? getDateReturned().toString().replaceAll("  ","    ") : "this" : "null");
  }
}

