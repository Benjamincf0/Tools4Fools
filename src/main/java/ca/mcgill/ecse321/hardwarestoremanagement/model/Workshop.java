/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Time;
import java.sql.Date;

// line 99 "model.ump"
// line 222 "model.ump"
@Entity
public class Workshop extends Service
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Workshop Attributes
  private Time startTime;
  private Time endTime;
  private int capacity;
  private double price;
  // The default fills in existing rows when the column is added.
  @Column(columnDefinition = "boolean default false")
  private boolean cancelled;

  //Workshop Associations
  @ManyToOne
  private Employee teacher;
  @ManyToOne
  private ToolType teaches;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Workshop(Date aStartDate, Date aEndDate, Time aStartTime, Time aEndTime, int aCapacity, double aPrice, Employee aTeacher)
  {
    super(aStartDate, aEndDate);
    startTime = aStartTime;
    endTime = aEndTime;
    capacity = aCapacity;
    price = aPrice;
    if (!setTeacher(aTeacher))
    {
      throw new RuntimeException("Unable to create Workshop due to aTeacher. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  public Workshop() {}

  //------------------------
  // INTERFACE
  //------------------------

  public boolean setStartTime(Time aStartTime)
  {
    boolean wasSet = false;
    startTime = aStartTime;
    wasSet = true;
    return wasSet;
  }

  public boolean setEndTime(Time aEndTime)
  {
    boolean wasSet = false;
    endTime = aEndTime;
    wasSet = true;
    return wasSet;
  }

  public boolean setCapacity(int aCapacity)
  {
    boolean wasSet = false;
    capacity = aCapacity;
    wasSet = true;
    return wasSet;
  }

  public boolean setPrice(double aPrice)
  {
    boolean wasSet = false;
    price = aPrice;
    wasSet = true;
    return wasSet;
  }

  public boolean setCancelled(boolean aCancelled)
  {
    boolean wasSet = false;
    cancelled = aCancelled;
    wasSet = true;
    return wasSet;
  }

  public boolean getCancelled()
  {
    return cancelled;
  }

  public Time getStartTime()
  {
    return startTime;
  }

  public Time getEndTime()
  {
    return endTime;
  }

  public int getCapacity()
  {
    return capacity;
  }

  public double getPrice()
  {
    return price;
  }
  /* Code from template association_GetOne */
  public Employee getTeacher()
  {
    return teacher;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setTeacher(Employee aNewTeacher)
  {
    boolean wasSet = false;
    if (aNewTeacher != null)
    {
      teacher = aNewTeacher;
      wasSet = true;
    }
    return wasSet;
  }

  /* Code from template association_GetOne */
  public ToolType getTeaches()
  {
    return teaches;
  }

  public boolean hasTeaches()
  {
    boolean has = teaches != null;
    return has;
  }
  /* Code from template association_SetUnidirectionalOptionalOne */
  public boolean setTeaches(ToolType aNewTeaches)
  {
    boolean wasSet = false;
    teaches = aNewTeaches;
    wasSet = true;
    return wasSet;
  }

  public void delete()
  {
    teacher = null;
    teaches = null;
    super.delete();
  }


  public String toString()
  {
    return super.toString() + "["+
            "capacity" + ":" + getCapacity()+ "," +
            "price" + ":" + getPrice()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "startTime" + "=" + (getStartTime() != null ? !getStartTime().equals(this)  ? getStartTime().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "endTime" + "=" + (getEndTime() != null ? !getEndTime().equals(this)  ? getEndTime().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "teacher = "+(getTeacher()!=null?Integer.toHexString(System.identityHashCode(getTeacher())):"null");
  }
}

