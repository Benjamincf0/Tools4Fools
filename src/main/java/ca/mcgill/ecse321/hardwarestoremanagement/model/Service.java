/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.util.*;
import java.sql.Date;

/**
 * SERVICES
 */
// line 73 "model.ump"
// line 212 "model.ump"
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public abstract class Service
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Service Attributes
  @Id
  @GeneratedValue
  private int id;
  private Date startDate;
  private Date endDate;

  //Service Associations
  @OneToMany
  private List<ToolNote> toolNotes;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Service(Date aStartDate, Date aEndDate)
  {
    startDate = aStartDate;
    endDate = aEndDate;
    toolNotes = new ArrayList<ToolNote>();
  }

  protected Service()
  {
    toolNotes = new ArrayList<ToolNote>();
  }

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

  public int getId()
  {
    return id;
  }

  public Date getStartDate()
  {
    return startDate;
  }

  public Date getEndDate()
  {
    return endDate;
  }
  /* Code from template association_GetMany */
  public ToolNote getToolNote(int index)
  {
    ToolNote aToolNote = toolNotes.get(index);
    return aToolNote;
  }

  public List<ToolNote> getToolNotes()
  {
    List<ToolNote> newToolNotes = Collections.unmodifiableList(toolNotes);
    return newToolNotes;
  }

  public int numberOfToolNotes()
  {
    int number = toolNotes.size();
    return number;
  }

  public boolean hasToolNotes()
  {
    boolean has = toolNotes.size() > 0;
    return has;
  }

  public int indexOfToolNote(ToolNote aToolNote)
  {
    int index = toolNotes.indexOf(aToolNote);
    return index;
  }
  /* Code from template association_MinimumNumberOfMethod */
  public static int minimumNumberOfToolNotes()
  {
    return 0;
  }
  /* Code from template association_AddUnidirectionalMany */
  public boolean addToolNote(ToolNote aToolNote)
  {
    boolean wasAdded = false;
    if (toolNotes.contains(aToolNote)) { return false; }
    toolNotes.add(aToolNote);
    wasAdded = true;
    return wasAdded;
  }

  public boolean removeToolNote(ToolNote aToolNote)
  {
    boolean wasRemoved = false;
    if (toolNotes.contains(aToolNote))
    {
      toolNotes.remove(aToolNote);
      wasRemoved = true;
    }
    return wasRemoved;
  }
  /* Code from template association_AddIndexControlFunctions */
  public boolean addToolNoteAt(ToolNote aToolNote, int index)
  {  
    boolean wasAdded = false;
    if(addToolNote(aToolNote))
    {
      if(index < 0 ) { index = 0; }
      if(index > numberOfToolNotes()) { index = numberOfToolNotes() - 1; }
      toolNotes.remove(aToolNote);
      toolNotes.add(index, aToolNote);
      wasAdded = true;
    }
    return wasAdded;
  }

  public boolean addOrMoveToolNoteAt(ToolNote aToolNote, int index)
  {
    boolean wasAdded = false;
    if(toolNotes.contains(aToolNote))
    {
      if(index < 0 ) { index = 0; }
      if(index > numberOfToolNotes()) { index = numberOfToolNotes() - 1; }
      toolNotes.remove(aToolNote);
      toolNotes.add(index, aToolNote);
      wasAdded = true;
    } 
    else 
    {
      wasAdded = addToolNoteAt(aToolNote, index);
    }
    return wasAdded;
  }

  public void delete()
  {
    toolNotes.clear();
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "startDate" + "=" + (getStartDate() != null ? !getStartDate().equals(this)  ? getStartDate().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "endDate" + "=" + (getEndDate() != null ? !getEndDate().equals(this)  ? getEndDate().toString().replaceAll("  ","    ") : "this" : "null");
  }
}

