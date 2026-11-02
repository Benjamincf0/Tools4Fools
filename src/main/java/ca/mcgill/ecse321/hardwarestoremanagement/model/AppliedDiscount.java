/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;
import java.io.Serializable;

/**
 * Replaces: 0..* Payment -- 0..* Discount
 */
// line 141 "model.ump"
// line 242 "model.ump"
@Entity
public class AppliedDiscount
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //AppliedDiscount Associations (composite primary key)
  @EmbeddedId
  private Key key;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public AppliedDiscount(Payment aPayment, Discount aDiscount)
  {
    if (aPayment == null)
    {
      throw new RuntimeException("Unable to create AppliedDiscount due to aPayment. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (aDiscount == null)
    {
      throw new RuntimeException("Unable to create AppliedDiscount due to aDiscount. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    key = new Key(aPayment, aDiscount);
    aPayment.addAppliedDiscount(this);
  }

  public AppliedDiscount() {}

  //------------------------
  // INTERFACE
  //------------------------

  public Key getKey()
  {
    return key;
  }

  public Payment getPayment()
  {
    return key.getPayment();
  }

  public Discount getDiscount()
  {
    return key.getDiscount();
  }

  public void delete()
  {
    key = null;
  }

  @Embeddable
  public static class Key implements Serializable
  {
    @ManyToOne
    private Payment payment;

    @ManyToOne
    private Discount discount;

    public Key() {}

    public Key(Payment aPayment, Discount aDiscount)
    {
      payment = aPayment;
      discount = aDiscount;
    }

    public Payment getPayment()
    {
      return payment;
    }

    public Discount getDiscount()
    {
      return discount;
    }

    // Keys match when both linked records have the same IDs.
    @Override
    public boolean equals(Object obj)
    {
      if (this == obj) { return true; }
      if (!(obj instanceof Key)) { return false; }
      Key other = (Key) obj;
      return payment.getId() == other.payment.getId() && discount.getId() == other.discount.getId();
    }

    // Use the same IDs as equals so matching keys have matching hashes.
    @Override
    public int hashCode()
    {
      return 31 * payment.getId() + discount.getId();
    }
  }

}
