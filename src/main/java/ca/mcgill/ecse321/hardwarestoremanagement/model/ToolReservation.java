/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;
import java.io.Serializable;

/**
 * Replaces: 1..* Tool reservedFor -- 0..* Service reserves
 */
// line 81 "model.ump"
// line 237 "model.ump"
@Entity
public class ToolReservation
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolReservation Associations (composite primary key)
  @EmbeddedId
  private Key key;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolReservation(Tool aReservedFor, Service aReserves)
  {
    if (aReservedFor == null)
    {
      throw new RuntimeException("Unable to create ToolReservation due to aReservedFor. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (aReserves == null)
    {
      throw new RuntimeException("Unable to create ToolReservation due to aReserves. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    key = new Key(aReservedFor, aReserves);
  }

  public ToolReservation() {}

  //------------------------
  // INTERFACE
  //------------------------

  public Key getKey()
  {
    return key;
  }

  public Tool getReservedFor()
  {
    return key.getReservedFor();
  }

  public Service getReserves()
  {
    return key.getReserves();
  }

  public void delete()
  {
    key = null;
  }

  @Embeddable
  public static class Key implements Serializable
  {
    @ManyToOne
    private Tool reservedFor;

    @ManyToOne
    private Service reserves;

    public Key() {}

    public Key(Tool aReservedFor, Service aReserves)
    {
      reservedFor = aReservedFor;
      reserves = aReserves;
    }

    public Tool getReservedFor()
    {
      return reservedFor;
    }

    public Service getReserves()
    {
      return reserves;
    }

    // Keys match when both linked records have the same IDs.
    @Override
    public boolean equals(Object obj)
    {
      if (this == obj) { return true; }
      if (!(obj instanceof Key)) { return false; }
      Key other = (Key) obj;
      return reservedFor.getId() == other.reservedFor.getId() && reserves.getId() == other.reserves.getId();
    }

    // Use the same IDs as equals so matching keys have matching hashes.
    @Override
    public int hashCode()
    {
      return 31 * reservedFor.getId() + reserves.getId();
    }
  }

}
