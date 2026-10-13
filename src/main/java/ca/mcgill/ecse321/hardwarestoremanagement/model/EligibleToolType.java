/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/



/**
 * Replaces: 0..* Discount -> 0..* ToolType
 */
// line 154 "model.ump"
public class EligibleToolType
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //EligibleToolType Associations
  private Discount discount;
  private ToolType toolType;

  //Helper Variables
  private int cachedHashCode;
  private boolean canSetDiscount;
  private boolean canSetToolType;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public EligibleToolType(Discount aDiscount, ToolType aToolType)
  {
    cachedHashCode = -1;
    canSetDiscount = true;
    canSetToolType = true;
    if (!setDiscount(aDiscount))
    {
      throw new RuntimeException("Unable to create EligibleToolType due to aDiscount. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setToolType(aToolType))
    {
      throw new RuntimeException("Unable to create EligibleToolType due to aToolType. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  //------------------------
  // INTERFACE
  //------------------------
  /* Code from template association_GetOne */
  public Discount getDiscount()
  {
    return discount;
  }
  /* Code from template association_GetOne */
  public ToolType getToolType()
  {
    return toolType;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setDiscount(Discount aNewDiscount)
  {
    boolean wasSet = false;
    if (!canSetDiscount) { return false; }
    if (aNewDiscount != null)
    {
      discount = aNewDiscount;
      wasSet = true;
    }
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setToolType(ToolType aNewToolType)
  {
    boolean wasSet = false;
    if (!canSetToolType) { return false; }
    if (aNewToolType != null)
    {
      toolType = aNewToolType;
      wasSet = true;
    }
    return wasSet;
  }

  public boolean equals(Object obj)
  {
    if (obj == null) { return false; }
    if (!getClass().equals(obj.getClass())) { return false; }

    EligibleToolType compareTo = (EligibleToolType)obj;
  
    if (getDiscount() == null && compareTo.getDiscount() != null)
    {
      return false;
    }
    else if (getDiscount() != null && !getDiscount().equals(compareTo.getDiscount()))
    {
      return false;
    }

    if (getToolType() == null && compareTo.getToolType() != null)
    {
      return false;
    }
    else if (getToolType() != null && !getToolType().equals(compareTo.getToolType()))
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
    if (getDiscount() != null)
    {
      cachedHashCode = cachedHashCode * 23 + getDiscount().hashCode();
    }
    else
    {
      cachedHashCode = cachedHashCode * 23;
    }
    if (getToolType() != null)
    {
      cachedHashCode = cachedHashCode * 23 + getToolType().hashCode();
    }
    else
    {
      cachedHashCode = cachedHashCode * 23;
    }

    canSetDiscount = false;
    canSetToolType = false;
    return cachedHashCode;
  }

  public void delete()
  {
    discount = null;
    toolType = null;
  }

}

