/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;
import java.io.Serializable;

/**
 * Replaces: 0..* Discount -> 0..* ToolType
 */
// line 154 "model.ump"
@Entity
public class EligibleToolType
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //EligibleToolType Associations (composite primary key)
  @EmbeddedId
  private Key key;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public EligibleToolType(Discount aDiscount, ToolType aToolType)
  {
    if (aDiscount == null)
    {
      throw new RuntimeException("Unable to create EligibleToolType due to aDiscount. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (aToolType == null)
    {
      throw new RuntimeException("Unable to create EligibleToolType due to aToolType. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    key = new Key(aDiscount, aToolType);
  }

  public EligibleToolType() {}

  //------------------------
  // INTERFACE
  //------------------------

  public Key getKey()
  {
    return key;
  }

  public Discount getDiscount()
  {
    return key.getDiscount();
  }

  public ToolType getToolType()
  {
    return key.getToolType();
  }

  public void delete()
  {
    key = null;
  }

  @Embeddable
  public static class Key implements Serializable
  {
    @ManyToOne
    private Discount discount;

    @ManyToOne
    private ToolType toolType;

    public Key() {}

    public Key(Discount aDiscount, ToolType aToolType)
    {
      discount = aDiscount;
      toolType = aToolType;
    }

    public Discount getDiscount()
    {
      return discount;
    }

    public ToolType getToolType()
    {
      return toolType;
    }

    // Keys match when both linked records have the same IDs.
    @Override
    public boolean equals(Object obj)
    {
      if (this == obj) { return true; }
      if (!(obj instanceof Key)) { return false; }
      Key other = (Key) obj;
      return discount.getId() == other.discount.getId() && toolType.getId() == other.toolType.getId();
    }

    // Use the same IDs as equals so matching keys have matching hashes.
    @Override
    public int hashCode()
    {
      return 31 * discount.getId() + toolType.getId();
    }
  }

}
