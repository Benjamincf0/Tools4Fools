/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;

/**
 * SERVICES
 */
// line 73 "model.ump"
// line 212 "model.ump"
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public abstract class Service
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Service Attributes
  @Id
  @GeneratedValue
  private int id;
  private Date startDate;
  private Date endDate;

  //Service Associations
  @ManyToOne
  private ToolNote toolNote;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Service(Date aStartDate, Date aEndDate, ToolNote aToolNote)
  {
    startDate = aStartDate;
    endDate = aEndDate;
    if (!setToolNote(aToolNote))
    {
      throw new RuntimeException("Unable to create Service due to aToolNote. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  protected Service() {}

  //------------------------
  // INTERFACE
  //------------------------

  public boolean setId(int aId)
  {
    boolean wasSet = false;
    id = aId;
    wasSet = true;
    return wasSet;
  }

  public boolean setStartDate(Date aStartDate)
  {
    boolean wasSet = false;
    startDate = aStartDate;
    wasSet = true;
    return wasSet;
  }

  public boolean setEndDate(Date aEndDate)
  {
    boolean wasSet = false;
    endDate = aEndDate;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public Date getStartDate()
  {
    return startDate;
  }

  public Date getEndDate()
  {
    return endDate;
  }
  /* Code from template association_GetOne */
  public ToolNote getToolNote()
  {
    return toolNote;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setToolNote(ToolNote aNewToolNote)
  {
    boolean wasSet = false;
    if (aNewToolNote != null)
    {
      toolNote = aNewToolNote;
      wasSet = true;
    }
    return wasSet;
  }

  public void delete()
  {
    toolNote = null;
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "startDate" + "=" + (getStartDate() != null ? !getStartDate().equals(this)  ? getStartDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "endDate" + "=" + (getEndDate() != null ? !getEndDate().equals(this)  ? getEndDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "toolNote = "+(getToolNote()!=null?Integer.toHexString(System.identityHashCode(getToolNote())):"null");
  }
}

