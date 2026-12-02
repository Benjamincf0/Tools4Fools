/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.38.0.9138.a49b0ba93 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;



// line 60 "model.ump"
// line 251 "model.ump"
@Entity
public class ToolType
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolType Attributes
  @Id
  @GeneratedValue
  private int id;
  @Column(unique=true)
  private String name;
  // Set by a future image upload; null until a tool type has an image.
  private String imageLocation;
  private double dailyRate;
  private boolean requiresCertification;
  // Existing rows get OTHER when the column is added.
  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  @org.hibernate.annotations.ColumnDefault("'OTHER'")
  private ToolCategory category = ToolCategory.OTHER;
  // Plain text that can contain newlines, so it needs more than the default 255 characters. Null when there is none.
  @Column(columnDefinition = "text")
  private String description;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolType(String aName, String aImageLocation, double aDailyRate, boolean aRequiresCertification, ToolCategory aCategory, String aDescription)
  {
    name = aName;
    imageLocation = aImageLocation;
    dailyRate = aDailyRate;
    requiresCertification = aRequiresCertification;
    category = aCategory;
    description = aDescription;
  }

  // Shorthand for a tool type with no image or description in the OTHER category.
  public ToolType(String aName, double aDailyRate, boolean aRequiresCertification)
  {
    this(aName, null, aDailyRate, aRequiresCertification, ToolCategory.OTHER, null);
  }

  public ToolType() {}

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

  public boolean setName(String aName)
  {
    boolean wasSet = false;
    name = aName;
    wasSet = true;
    return wasSet;
  }

  public boolean setImageLocation(String aImageLocation)
  {
    boolean wasSet = false;
    imageLocation = aImageLocation;
    wasSet = true;
    return wasSet;
  }

  public boolean setDailyRate(double aDailyRate)
  {
    boolean wasSet = false;
    dailyRate = aDailyRate;
    wasSet = true;
    return wasSet;
  }

  public boolean setRequiresCertification(boolean aRequiresCertification)
  {
    boolean wasSet = false;
    requiresCertification = aRequiresCertification;
    wasSet = true;
    return wasSet;
  }

  public boolean setCategory(ToolCategory aCategory)
  {
    boolean wasSet = false;
    category = aCategory;
    wasSet = true;
    return wasSet;
  }

  public boolean setDescription(String aDescription)
  {
    boolean wasSet = false;
    description = aDescription;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public String getName()
  {
    return name;
  }

  public String getImageLocation()
  {
    return imageLocation;
  }

  public double getDailyRate()
  {
    return dailyRate;
  }

  public boolean getRequiresCertification()
  {
    return requiresCertification;
  }

  public ToolCategory getCategory()
  {
    return category;
  }

  public String getDescription()
  {
    return description;
  }

  public void delete()
  {}


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "name" + ":" + getName()+ "," +
            "imageLocation" + ":" + getImageLocation()+ "," +
            "dailyRate" + ":" + getDailyRate()+ "," +
            "requiresCertification" + ":" + getRequiresCertification()+ "," +
            "description" + ":" + getDescription()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "category" + "=" + (getCategory() != null ? !getCategory().equals(this)  ? getCategory().toString().replaceAll("  ","    ") : "this" : "null");
  }
}
