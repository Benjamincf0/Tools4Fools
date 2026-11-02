/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.sql.Date;

// line 47 "model.ump"
// line 207 "model.ump"
@Entity
public class ToolNote
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //ToolNote Attributes
  @Id
  @GeneratedValue
  private int id;
  private Date date;
  private String contents;
  @Enumerated(EnumType.STRING)
  private ToolCondition conditionObserved;

  //ToolNote Associations
  @ManyToOne(optional = false)
  private Tool tool;
  @ManyToOne
  private Employee author;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public ToolNote(Date aDate, String aContents, ToolCondition aConditionObserved, Tool aTool, Employee aAuthor)
  {
    date = aDate;
    contents = aContents;
    conditionObserved = aConditionObserved;
    if (aTool == null)
    {
      throw new RuntimeException("Unable to create ToolNote due to aTool. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
    aTool.addNote(this);
    if (!setAuthor(aAuthor))
    {
      throw new RuntimeException("Unable to create ToolNote due to aAuthor. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  public ToolNote() {}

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

  public boolean setDate(Date aDate)
  {
    boolean wasSet = false;
    date = aDate;
    wasSet = true;
    return wasSet;
  }

  public boolean setContents(String aContents)
  {
    boolean wasSet = false;
    contents = aContents;
    wasSet = true;
    return wasSet;
  }

  public boolean setConditionObserved(ToolCondition aConditionObserved)
  {
    boolean wasSet = false;
    conditionObserved = aConditionObserved;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public ToolCondition getConditionObserved()
  {
    return conditionObserved;
  }

  public Date getDate()
  {
    return date;
  }

  public String getContents()
  {
    return contents;
  }
  /* Code from template association_GetOne */
  public Tool getTool()
  {
    return tool;
  }
  /* Code from template association_GetOne */
  public Employee getAuthor()
  {
    return author;
  }
  /* Code from template association_SetOneToMany */
  public boolean setTool(Tool aNewTool)
  {
    boolean wasSet = false;
    if (aNewTool == null)
    {
      return wasSet;
    }
    tool = aNewTool;
    // Also add this note to the new tool's list (addNote returns false if it is already there).
    if (aNewTool.indexOfNote(this) == -1)
    {
      aNewTool.addNote(this);
    }
    wasSet = true;
    return wasSet;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setAuthor(Employee aNewAuthor)
  {
    boolean wasSet = false;
    if (aNewAuthor != null)
    {
      author = aNewAuthor;
      wasSet = true;
    }
    return wasSet;
  }

  public void delete()
  {
    tool = null;
    author = null;
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "contents" + ":" + getContents()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "date" + "=" + (getDate() != null ? !getDate().equals(this)  ? getDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "tool = "+(getTool()!=null?Integer.toHexString(System.identityHashCode(getTool())):"null") + System.getProperties().getProperty("line.separator") +
            "  " + "author = "+(getAuthor()!=null?Integer.toHexString(System.identityHashCode(getAuthor())):"null");
  }
}

