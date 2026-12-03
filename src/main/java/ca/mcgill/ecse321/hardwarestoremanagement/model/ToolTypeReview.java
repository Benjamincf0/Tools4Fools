/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.38.0.9138.a49b0ba93 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;

// line 81 "model.ump"
@Entity
// One review per customer per tool type; saving again updates it.
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"author_id", "tool_type_id"}))
public class ToolTypeReview
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolTypeReview Attributes
  @Id
  @GeneratedValue
  private int id;
  private int rating;
  // Null when the customer left only a rating.
  @Column(columnDefinition = "text")
  private String comment;
  private Date date;

  //ToolTypeReview Associations
  @ManyToOne(optional = false)
  private Customer author;
  @ManyToOne(optional = false)
  private ToolType toolType;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolTypeReview(int aRating, String aComment, Date aDate, Customer aAuthor, ToolType aToolType)
  {
    rating = aRating;
    comment = aComment;
    date = aDate;
    if (!setAuthor(aAuthor))
    {
      throw new RuntimeException("Unable to create ToolTypeReview due to aAuthor. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    if (!setToolType(aToolType))
    {
      throw new RuntimeException("Unable to create ToolTypeReview due to aToolType. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  public ToolTypeReview() {}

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

  public boolean setRating(int aRating)
  {
    boolean wasSet = false;
    rating = aRating;
    wasSet = true;
    return wasSet;
  }

  public boolean setComment(String aComment)
  {
    boolean wasSet = false;
    comment = aComment;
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

  public int getId()
  {
    return id;
  }

  public int getRating()
  {
    return rating;
  }

  public String getComment()
  {
    return comment;
  }

  public Date getDate()
  {
    return date;
  }
  /* Code from template association_GetOne */
  public Customer getAuthor()
  {
    return author;
  }
  /* Code from template association_GetOne */
  public ToolType getToolType()
  {
    return toolType;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setAuthor(Customer aNewAuthor)
  {
    boolean wasSet = false;
    if (aNewAuthor != null)
    {
      author = aNewAuthor;
      wasSet = true;
    }
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setToolType(ToolType aNewToolType)
  {
    boolean wasSet = false;
    if (aNewToolType != null)
    {
      toolType = aNewToolType;
      wasSet = true;
    }
    return wasSet;
  }

  public void delete()
  {
    author = null;
    toolType = null;
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "rating" + ":" + getRating()+ "," +
            "comment" + ":" + getComment()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "date" + "=" + (getDate() != null ? !getDate().equals(this)  ? getDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "author = "+(getAuthor()!=null?Integer.toHexString(System.identityHashCode(getAuthor())):"null") + System.getProperties().getProperty("line.separator") +
            "  " + "toolType = "+(getToolType()!=null?Integer.toHexString(System.identityHashCode(getToolType())):"null");
  }
}
