/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;
import java.sql.Time;
import java.util.*;

/**
 * Payments and Discounts
 * Replaces: associationClass Payment between Customer and Service
 */
// line 114 "model.ump"
// line 227 "model.ump"
@Entity
public class Payment
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Payment Attributes
  @Id
  @GeneratedValue
  private int id;
  private double amount;
  private Date date;
  private Time time;
  // The default fills in existing rows when the column is added.
  @Column(columnDefinition = "boolean default false")
  private boolean refunded;

  //Payment Associations
  @ManyToOne
  private Customer customer;
  @ManyToOne
  private Service service;
  // Composition: deleting a payment also deletes its applied discounts.
  @OneToMany(mappedBy = "key.payment", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<AppliedDiscount> appliedDiscounts = new ArrayList<AppliedDiscount>();

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Payment(double aAmount, Date aDate, Time aTime, Customer aCustomer, Service aService)
  {
    amount = aAmount;
    date = aDate;
    time = aTime;
    if (!setCustomer(aCustomer))
    {
      throw new RuntimeException("Unable to create Payment due to aCustomer. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setService(aService))
    {
      throw new RuntimeException("Unable to create Payment due to aService. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  public Payment() {}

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

  public boolean setAmount(double aAmount)
  {
    boolean wasSet = false;
    amount = aAmount;
    wasSet = true;
    return wasSet;
  }

  public boolean setDate(Date aDate)
  {
    boolean wasSet = false;
    date = aDate;
    wasSet = true;
    return wasSet;
  }

  public boolean setTime(Time aTime)
  {
    boolean wasSet = false;
    time = aTime;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public boolean setRefunded(boolean aRefunded)
  {
    boolean wasSet = false;
    refunded = aRefunded;
    wasSet = true;
    return wasSet;
  }

  public boolean getRefunded()
  {
    return refunded;
  }

  public double getAmount()
  {
    return amount;
  }

  public Date getDate()
  {
    return date;
  }

  public Time getTime()
  {
    return time;
  }
  /* Code from template association_GetOne */
  public Customer getCustomer()
  {
    return customer;
  }
  /* Code from template association_GetOne */
  public Service getService()
  {
    return service;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setCustomer(Customer aNewCustomer)
  {
    boolean wasSet = false;
    if (aNewCustomer != null)
    {
      customer = aNewCustomer;
      wasSet = true;
    }
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setService(Service aNewService)
  {
    boolean wasSet = false;
    if (aNewService != null)
    {
      service = aNewService;
      wasSet = true;
    }
    return wasSet;
  }

  /* Code from template association_GetMany */
  public AppliedDiscount getAppliedDiscount(int index)
  {
    AppliedDiscount aAppliedDiscount = appliedDiscounts.get(index);
    return aAppliedDiscount;
  }

  public List<AppliedDiscount> getAppliedDiscounts()
  {
    List<AppliedDiscount> newAppliedDiscounts = Collections.unmodifiableList(appliedDiscounts);
    return newAppliedDiscounts;
  }

  public int numberOfAppliedDiscounts()
  {
    int number = appliedDiscounts.size();
    return number;
  }

  public boolean hasAppliedDiscounts()
  {
    boolean has = appliedDiscounts.size() > 0;
    return has;
  }

  public int indexOfAppliedDiscount(AppliedDiscount aAppliedDiscount)
  {
    int index = appliedDiscounts.indexOf(aAppliedDiscount);
    return index;
  }
  /* Code from template association_MinimumNumberOfMethod */
  public static int minimumNumberOfAppliedDiscounts()
  {
    return 0;
  }

  // An applied discount's payment is part of its key and can't change, so this only accepts discounts made for this payment.
  public boolean addAppliedDiscount(AppliedDiscount aAppliedDiscount)
  {
    boolean wasAdded = false;
    if (appliedDiscounts.contains(aAppliedDiscount) || aAppliedDiscount.getPayment() != this)
    {
      return wasAdded;
    }
    appliedDiscounts.add(aAppliedDiscount);
    wasAdded = true;
    return wasAdded;
  }

  public boolean removeAppliedDiscount(AppliedDiscount aAppliedDiscount)
  {
    boolean wasRemoved = false;
    // An applied discount needs its payment, so removing it here deletes it (orphanRemoval).
    if (appliedDiscounts.contains(aAppliedDiscount))
    {
      appliedDiscounts.remove(aAppliedDiscount);
      wasRemoved = true;
    }
    return wasRemoved;
  }

  public void delete()
  {
    customer = null;
    service = null;
    appliedDiscounts.clear();
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "amount" + ":" + getAmount()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "date" + "=" + (getDate() != null ? !getDate().equals(this)  ? getDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "time" + "=" + (getTime() != null ? !getTime().equals(this)  ? getTime().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "customer = "+(getCustomer()!=null?Integer.toHexString(System.identityHashCode(getCustomer())):"null") + System.getProperties().getProperty("line.separator") +
            "  " + "service = "+(getService()!=null?Integer.toHexString(System.identityHashCode(getService())):"null");
  }
}

