/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;



/**
 * TOOLS
 */
// line 34 "model.ump"
// line 197 "model.ump"
@Entity
public class Tool
{

  //------------------------
  // ENUMERATIONS
  //------------------------

  public enum ToolStatus { IN_CIRCULATION, UNDER_REPAIR, REMOVED }

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Tool Attributes
  @Id
  @GeneratedValue
  private int id;
  private String serialNumber;
  @Enumerated(EnumType.STRING)
  private ToolStatus status;

  //Tool Associations
  @ManyToOne(optional = false)
  private ToolType type;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Tool(String aSerialNumber, ToolStatus aStatus, ToolType aType)
  {
    serialNumber = aSerialNumber;
    status = aStatus;
    if (!setType(aType))
    {
      throw new RuntimeException("Unable to create Tool due to aType. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  public Tool() {}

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

  public boolean setSerialNumber(String aSerialNumber)
  {
    boolean wasSet = false;
    serialNumber = aSerialNumber;
    wasSet = true;
    return wasSet;
  }

  public boolean setStatus(ToolStatus aStatus)
  {
    boolean wasSet = false;
    status = aStatus;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public String getSerialNumber()
  {
    return serialNumber;
  }

  public ToolStatus getStatus()
  {
    return status;
  }
  /* Code from template association_GetOne */
  public ToolType getType()
  {
    return type;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setType(ToolType aNewType)
  {
    boolean wasSet = false;
    if (aNewType != null)
    {
      type = aNewType;
      wasSet = true;
    }
    return wasSet;
  }

  public void delete()
  {
    type = null;
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "serialNumber" + ":" + getSerialNumber()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "status" + "=" + (getStatus() != null ? !getStatus().equals(this)  ? getStatus().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "type = "+(getType()!=null?Integer.toHexString(System.identityHashCode(getType())):"null");
  }
}

