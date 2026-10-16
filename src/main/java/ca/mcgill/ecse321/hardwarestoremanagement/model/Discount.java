/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;

// line 129 "model.ump"
// line 232 "model.ump"
@Entity
public class Discount
{

  //------------------------
  // ENUMERATIONS
  //------------------------

  public enum DiscountRuleType { TOOL_QUANTITY, WORKSHOP_QUANTITY, PURCHASE_AMOUNT, TOOLS_RENTED_IN_LAST_MONTH, WORKSHOPS_ATTENDED_IN_LAST_YEAR }

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Discount Attributes
  @Id
  @GeneratedValue
  private int id;
  private double percentageDiscount;
  private double fixedDiscount;
  @Enumerated(EnumType.STRING)
  private DiscountRuleType ruleType;
  private double threshold;
  private Date startDate;
  private Date endDate;
  private boolean combinable;
  private boolean appliesToWorkshop;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Discount(double aPercentageDiscount, double aFixedDiscount, DiscountRuleType aRuleType, double aThreshold, Date aStartDate, Date aEndDate, boolean aCombinable, boolean aAppliesToWorkshop)
  {
    percentageDiscount = aPercentageDiscount;
    fixedDiscount = aFixedDiscount;
    ruleType = aRuleType;
    threshold = aThreshold;
    startDate = aStartDate;
    endDate = aEndDate;
    combinable = aCombinable;
    appliesToWorkshop = aAppliesToWorkshop;
  }

  public Discount() {}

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

  public boolean setPercentageDiscount(double aPercentageDiscount)
  {
    boolean wasSet = false;
    percentageDiscount = aPercentageDiscount;
    wasSet = true;
    return wasSet;
  }

  public boolean setFixedDiscount(double aFixedDiscount)
  {
    boolean wasSet = false;
    fixedDiscount = aFixedDiscount;
    wasSet = true;
    return wasSet;
  }

  public boolean setRuleType(DiscountRuleType aRuleType)
  {
    boolean wasSet = false;
    ruleType = aRuleType;
    wasSet = true;
    return wasSet;
  }

  public boolean setThreshold(double aThreshold)
  {
    boolean wasSet = false;
    threshold = aThreshold;
    wasSet = true;
    return wasSet;
  }

  public boolean setStartDate(Date aStartDate)
  {
    boolean wasSet = false;
    startDate = aStartDate;
    wasSet = true;
    return wasSet;
  }

  public boolean setEndDate(Date aEndDate)
  {
    boolean wasSet = false;
    endDate = aEndDate;
    wasSet = true;
    return wasSet;
  }

  public boolean setCombinable(boolean aCombinable)
  {
    boolean wasSet = false;
    combinable = aCombinable;
    wasSet = true;
    return wasSet;
  }

  public boolean setAppliesToWorkshop(boolean aAppliesToWorkshop)
  {
    boolean wasSet = false;
    appliesToWorkshop = aAppliesToWorkshop;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public double getPercentageDiscount()
  {
    return percentageDiscount;
  }

  public double getFixedDiscount()
  {
    return fixedDiscount;
  }

  public DiscountRuleType getRuleType()
  {
    return ruleType;
  }

  public double getThreshold()
  {
    return threshold;
  }

  public Date getStartDate()
  {
    return startDate;
  }

  public Date getEndDate()
  {
    return endDate;
  }

  public boolean getCombinable()
  {
    return combinable;
  }
  /* Code from template attribute_IsBoolean */
  public boolean isCombinable()
  {
    return combinable;
  }

  public boolean getAppliesToWorkshop()
  {
    return appliesToWorkshop;
  }
  /* Code from template attribute_IsBoolean */
  public boolean isAppliesToWorkshop()
  {
    return appliesToWorkshop;
  }

  public void delete()
  {}


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "percentageDiscount" + ":" + getPercentageDiscount()+ "," +
            "fixedDiscount" + ":" + getFixedDiscount()+ "," +
            "threshold" + ":" + getThreshold()+ "," +
            "combinable" + ":" + getCombinable()+ "," +
            "appliesToWorkshop" + ":" + getAppliesToWorkshop()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "ruleType" + "=" + (getRuleType() != null ? !getRuleType().equals(this)  ? getRuleType().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "startDate" + "=" + (getStartDate() != null ? !getStartDate().equals(this)  ? getStartDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "endDate" + "=" + (getEndDate() != null ? !getEndDate().equals(this)  ? getEndDate().toString().replaceAll("  ","    ") : "this" : "null");
  }
}

