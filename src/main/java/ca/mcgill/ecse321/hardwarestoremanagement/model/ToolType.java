/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/



// line 40 "model.ump"
// line 202 "model.ump"
public class ToolType
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolType Attributes
  private int id;
  private String name;
  private double dailyRate;
  private boolean requiresCertification;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolType(int aId, String aName, double aDailyRate, boolean aRequiresCertification)
  {
    id = aId;
    name = aName;
    dailyRate = aDailyRate;
    requiresCertification = aRequiresCertification;
  }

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

