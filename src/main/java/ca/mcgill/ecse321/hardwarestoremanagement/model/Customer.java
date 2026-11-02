/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.util.*;

// line 20 "model.ump"
// line 182 "model.ump"
@Entity
public class Customer extends UserRole
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Customer Associations
  // Composition: deleting a customer also deletes their certificates.
  @OneToMany(mappedBy = "holder", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<Certificate> certificates = new ArrayList<Certificate>();

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Customer()
  {
    super();
  }

  //------------------------
  // INTERFACE
  //------------------------
  /* Code from template association_GetMany */
  public Certificate getCertificate(int index)
  {
    Certificate aCertificate = certificates.get(index);
    return aCertificate;
  }

  public List<Certificate> getCertificates()
  {
    List<Certificate> newCertificates = Collections.unmodifiableList(certificates);
    return newCertificates;
  }

  public int numberOfCertificates()
  {
    int number = certificates.size();
    return number;
  }

  public boolean hasCertificates()
  {
    boolean has = certificates.size() > 0;
    return has;
  }

  public int indexOfCertificate(Certificate aCertificate)
  {
    int index = certificates.indexOf(aCertificate);
    return index;
  }
  /* Code from template association_MinimumNumberOfMethod */
  public static int minimumNumberOfCertificates()
  {
    return 0;
  }
  /* Code from template association_AddManyToOne */
  public boolean addCertificate(Certificate aCertificate)
  {
    boolean wasAdded = false;
    if (certificates.contains(aCertificate)) { return false; }
    // Move the certificate over if it currently belongs to another customer.
    Customer existingHolder = aCertificate.getHolder();
    if (existingHolder != null && !this.equals(existingHolder))
    {
      existingHolder.certificates.remove(aCertificate);
    }
    // Add to the list first so setHolder sees the certificate is already here and doesn't call back.
    certificates.add(aCertificate);
    if (!this.equals(existingHolder))
    {
      aCertificate.setHolder(this);
    }
    wasAdded = true;
    return wasAdded;
  }

  public boolean removeCertificate(Certificate aCertificate)
  {
    boolean wasRemoved = false;
    // A certificate always needs a holder, so removing it from its holder deletes it (orphanRemoval).
    if (certificates.contains(aCertificate))
    {
      certificates.remove(aCertificate);
      wasRemoved = true;
    }
    return wasRemoved;
  }

  public void delete()
  {
    certificates.clear();
    super.delete();
  }

}
