/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;

@Entity
public class Certificate
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Certificate Attributes
  @Id
  @GeneratedValue
  private int id;
  private Date dateIssued;

  //Certificate Associations
  @ManyToOne(optional = false)
  private Customer holder;
  @ManyToOne(optional = false)
  private ToolType certifiedFor;
  @ManyToOne(optional = false)
  private Workshop earnedFrom;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Certificate(Date aDateIssued, Customer aHolder, ToolType aCertifiedFor, Workshop aEarnedFrom)
  {
    dateIssued = aDateIssued;
    if (aHolder == null)
    {
      throw new RuntimeException("Unable to create Certificate due to aHolder. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setCertifiedFor(aCertifiedFor))
    {
      throw new RuntimeException("Unable to create Certificate due to aCertifiedFor. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setEarnedFrom(aEarnedFrom))
    {
      throw new RuntimeException("Unable to create Certificate due to aEarnedFrom. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    // Keep both sides of the composition in sync.
    aHolder.addCertificate(this);
  }

  public Certificate() {}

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

  public boolean setDateIssued(Date aDateIssued)
  {
    boolean wasSet = false;
    dateIssued = aDateIssued;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public Date getDateIssued()
  {
    return dateIssued;
  }
  /* Code from template association_GetOne */
  public Customer getHolder()
  {
    return holder;
  }
  /* Code from template association_GetOne */
  public ToolType getCertifiedFor()
  {
    return certifiedFor;
  }
  /* Code from template association_GetOne */
  public Workshop getEarnedFrom()
  {
    return earnedFrom;
  }
  /* Code from template association_SetOneToMany */
  public boolean setHolder(Customer aNewHolder)
  {
    boolean wasSet = false;
    if (aNewHolder == null)
    {
      return wasSet;
    }
    holder = aNewHolder;
    // Also add this certificate to the new holder's list (addCertificate returns false if it is already there).
    if (aNewHolder.indexOfCertificate(this) == -1)
    {
      aNewHolder.addCertificate(this);
    }
    wasSet = true;
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setCertifiedFor(ToolType aNewCertifiedFor)
  {
    boolean wasSet = false;
    if (aNewCertifiedFor != null)
    {
      certifiedFor = aNewCertifiedFor;
      wasSet = true;
    }
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setEarnedFrom(Workshop aNewEarnedFrom)
  {
    boolean wasSet = false;
    if (aNewEarnedFrom != null)
    {
      earnedFrom = aNewEarnedFrom;
      wasSet = true;
    }
    return wasSet;
  }

  public void delete()
  {
    holder = null;
    certifiedFor = null;
    earnedFrom = null;
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "dateIssued" + "=" + (getDateIssued() != null ? !getDateIssued().equals(this)  ? getDateIssued().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "holder = "+(getHolder()!=null?Integer.toHexString(System.identityHashCode(getHolder())):"null") + System.getProperties().getProperty("line.separator") +
            "  " + "certifiedFor = "+(getCertifiedFor()!=null?Integer.toHexString(System.identityHashCode(getCertifiedFor())):"null") + System.getProperties().getProperty("line.separator") +
            "  " + "earnedFrom = "+(getEarnedFrom()!=null?Integer.toHexString(System.identityHashCode(getEarnedFrom())):"null");
  }
}
