/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/



/**
 * Replaces: 1..* Tool reservedFor -- 0..* Service reserves
 */
// line 81 "model.ump"
// line 237 "model.ump"
public class ToolReservation
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolReservation Associations
  private Tool reservedFor;
  private Service reserves;

  //Helper Variables
  private int cachedHashCode;
  private boolean canSetReservedFor;
  private boolean canSetReserves;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolReservation(Tool aReservedFor, Service aReserves)
  {
    cachedHashCode = -1;
    canSetReservedFor = true;
    canSetReserves = true;
    if (!setReservedFor(aReservedFor))
    {
      throw new RuntimeException("Unable to create ToolReservation due to aReservedFor. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setReserves(aReserves))
    {
      throw new RuntimeException("Unable to create ToolReservation due to aReserves. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  //------------------------
  // INTERFACE
  //------------------------
  /* Code from template association_GetOne */
  public Tool getReservedFor()
  {
    return reservedFor;
  }
  /* Code from template association_GetOne */
  public Service getReserves()
  {
    return reserves;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setReservedFor(Tool aNewReservedFor)
  {
    boolean wasSet = false;
    if (!canSetReservedFor) { return false; }
    if (aNewReservedFor != null)
    {
      reservedFor = aNewReservedFor;
      wasSet = true;
    }
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setReserves(Service aNewReserves)
  {
    boolean wasSet = false;
    if (!canSetReserves) { return false; }
    if (aNewReserves != null)
    {
      reserves = aNewReserves;
      wasSet = true;
    }
    return wasSet;
  }

  public boolean equals(Object obj)
  {
    if (obj == null) { return false; }
    if (!getClass().equals(obj.getClass())) { return false; }

    ToolReservation compareTo = (ToolReservation)obj;
  
    if (getReservedFor() == null && compareTo.getReservedFor() != null)
    {
      return false;
    }
    else if (getReservedFor() != null && !getReservedFor().equals(compareTo.getReservedFor()))
    {
      return false;
    }

    if (getReserves() == null && compareTo.getReserves() != null)
    {
      return false;
    }
    else if (getReserves() != null && !getReserves().equals(compareTo.getReserves()))
    {
      return false;
    }

    return true;
  }

  public int hashCode()
  {
    if (cachedHashCode != -1)
    {
      return cachedHashCode;
    }
    cachedHashCode = 17;
    if (getReservedFor() != null)
    {
      cachedHashCode = cachedHashCode * 23 + getReservedFor().hashCode();
    }
    else
    {
      cachedHashCode = cachedHashCode * 23;
    }
    if (getReserves() != null)
    {
      cachedHashCode = cachedHashCode * 23 + getReserves().hashCode();
    }
    else
    {
      cachedHashCode = cachedHashCode * 23;
    }

    canSetReservedFor = false;
    canSetReserves = false;
    return cachedHashCode;
  }

  public void delete()
  {
    reservedFor = null;
    reserves = null;
  }

}

