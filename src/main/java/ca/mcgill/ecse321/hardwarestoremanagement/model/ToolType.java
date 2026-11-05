/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;



// line 40 "model.ump"
// line 202 "model.ump"
@Entity
public class ToolType
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolType Attributes
  @Id
  @GeneratedValue
  private int id;
  @Column(unique=true)
  private String name;
  private double dailyRate;
  private boolean requiresCertification;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolType(String aName, double aDailyRate, boolean aRequiresCertification)
  {
    name = aName;
    dailyRate = aDailyRate;
    requiresCertification = aRequiresCertification;
  }

  public ToolType() {}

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

  public boolean setName(String aName)
  {
    boolean wasSet = false;
    name = aName;
    wasSet = true;
    return wasSet;
  }

  public boolean setDailyRate(double aDailyRate)
  {
    boolean wasSet = false;
    dailyRate = aDailyRate;
    wasSet = true;
    return wasSet;
  }

  public boolean setRequiresCertification(boolean aRequiresCertification)
  {
    boolean wasSet = false;
    requiresCertification = aRequiresCertification;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public String getName()
  {
    return name;
  }

  public double getDailyRate()
  {
    return dailyRate;
  }

  public boolean getRequiresCertification()
  {
    return requiresCertification;
  }

  public void delete()
  {}


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "name" + ":" + getName()+ "," +
            "dailyRate" + ":" + getDailyRate()+ "," +
            "requiresCertification" + ":" + getRequiresCertification()+ "]";
  }
}

