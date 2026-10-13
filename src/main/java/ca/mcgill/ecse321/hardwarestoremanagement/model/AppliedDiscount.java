/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/



/**
 * Replaces: 0..* Payment -- 0..* Discount
 */
// line 141 "model.ump"
// line 242 "model.ump"
public class AppliedDiscount
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //AppliedDiscount Associations
  private Payment payment;
  private Discount discount;

  //Helper Variables
  private int cachedHashCode;
  private boolean canSetPayment;
  private boolean canSetDiscount;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public AppliedDiscount(Payment aPayment, Discount aDiscount)
  {
    cachedHashCode = -1;
    canSetPayment = true;
    canSetDiscount = true;
    if (!setPayment(aPayment))
    {
      throw new RuntimeException("Unable to create AppliedDiscount due to aPayment. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setDiscount(aDiscount))
    {
      throw new RuntimeException("Unable to create AppliedDiscount due to aDiscount. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  //------------------------
  // INTERFACE
  //------------------------
  /* Code from template association_GetOne */
  public Payment getPayment()
  {
    return payment;
  }
  /* Code from template association_GetOne */
  public Discount getDiscount()
  {
    return discount;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setPayment(Payment aNewPayment)
  {
    boolean wasSet = false;
    if (!canSetPayment) { return false; }
    if (aNewPayment != null)
    {
      payment = aNewPayment;
      wasSet = true;
    }
    return wasSet;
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

  public boolean equals(Object obj)
  {
    if (obj == null) { return false; }
    if (!getClass().equals(obj.getClass())) { return false; }

    AppliedDiscount compareTo = (AppliedDiscount)obj;
  
    if (getPayment() == null && compareTo.getPayment() != null)
    {
      return false;
    }
    else if (getPayment() != null && !getPayment().equals(compareTo.getPayment()))
    {
      return false;
    }

    if (getDiscount() == null && compareTo.getDiscount() != null)
    {
      return false;
    }
    else if (getDiscount() != null && !getDiscount().equals(compareTo.getDiscount()))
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
    if (getPayment() != null)
    {
      cachedHashCode = cachedHashCode * 23 + getPayment().hashCode();
    }
    else
    {
      cachedHashCode = cachedHashCode * 23;
    }
    if (getDiscount() != null)
    {
      cachedHashCode = cachedHashCode * 23 + getDiscount().hashCode();
    }
    else
    {
      cachedHashCode = cachedHashCode * 23;
    }

    canSetPayment = false;
    canSetDiscount = false;
    return cachedHashCode;
  }

  public void delete()
  {
    payment = null;
    discount = null;
  }

}

