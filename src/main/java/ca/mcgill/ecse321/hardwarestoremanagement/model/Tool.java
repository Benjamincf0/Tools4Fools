/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.util.*;

/**
 * TOOLS
 */
// line 34 "model.ump"
// line 197 "model.ump"
@Entity
public class Tool
{

  //------------------------
  // ENUMERATIONS
  //------------------------

  public enum ToolStatus { IN_CIRCULATION, AWAITING_INSPECTION, UNDER_REPAIR, REMOVED }

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Tool Attributes
  @Id
  @GeneratedValue
  private int id;
  @Column(unique=true)
  private String serialNumber;
  @Enumerated(EnumType.STRING)
  private ToolStatus status;
  @Enumerated(EnumType.STRING)
  private ToolCondition condition;

  //Tool Associations
  @ManyToOne(optional = false)
  private ToolType type;
  // Composition: deleting a tool also deletes its notes.
  @OneToMany(mappedBy = "tool", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<ToolNote> note = new ArrayList<ToolNote>();

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Tool(String aSerialNumber, ToolStatus aStatus, ToolCondition aCondition, ToolType aType)
  {
    serialNumber = aSerialNumber;
    status = aStatus;
    condition = aCondition;
    if (!setType(aType))
    {
      throw new RuntimeException("Unable to create Tool due to aType. See https://manual.umple.org?RE002ViolationofAssociationMultiplicity.html");
    }
  }

  public Tool() {}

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

  public boolean setSerialNumber(String aSerialNumber)
  {
    boolean wasSet = false;
    serialNumber = aSerialNumber;
    wasSet = true;
    return wasSet;
  }

  public boolean setStatus(ToolStatus aStatus)
  {
    boolean wasSet = false;
    status = aStatus;
    wasSet = true;
    return wasSet;
  }

  public boolean setCondition(ToolCondition aCondition)
  {
    boolean wasSet = false;
    condition = aCondition;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public String getSerialNumber()
  {
    return serialNumber;
  }

  public ToolStatus getStatus()
  {
    return status;
  }

  public ToolCondition getCondition()
  {
    return condition;
  }
  /* Code from template association_GetOne */
  public ToolType getType()
  {
    return type;
  }
  /* Code from template association_SetUnidirectionalOne */
  public boolean setType(ToolType aNewType)
  {
    boolean wasSet = false;
    if (aNewType != null)
    {
      type = aNewType;
      wasSet = true;
    }
    return wasSet;
  }
  /* Code from template association_GetMany */
  public ToolNote getNote(int index)
  {
    ToolNote aNote = note.get(index);
    return aNote;
  }

  public List<ToolNote> getNote()
  {
    List<ToolNote> newNote = Collections.unmodifiableList(note);
    return newNote;
  }

  public int numberOfNote()
  {
    int number = note.size();
    return number;
  }

  public boolean hasNote()
  {
    boolean has = note.size() > 0;
    return has;
  }

  public int indexOfNote(ToolNote aNote)
  {
    int index = note.indexOf(aNote);
    return index;
  }
  /* Code from template association_MinimumNumberOfMethod */
  public static int minimumNumberOfNote()
  {
    return 0;
  }
  /* Code from template association_AddManyToOne */
  public boolean addNote(ToolNote aNote)
  {
    boolean wasAdded = false;
    if (note.contains(aNote)) { return false; }
    // Move the note over if it currently belongs to another tool.
    Tool existingTool = aNote.getTool();
    if (existingTool != null && !this.equals(existingTool))
    {
      existingTool.note.remove(aNote);
    }
    // Add to the list first so setTool sees the note is already here and doesn't call back.
    note.add(aNote);
    if (!this.equals(existingTool))
    {
      aNote.setTool(this);
    }
    wasAdded = true;
    return wasAdded;
  }

  public boolean removeNote(ToolNote aNote)
  {
    boolean wasRemoved = false;
    // A note always needs a tool, so removing it from its tool deletes it (orphanRemoval).
    if (note.contains(aNote))
    {
      note.remove(aNote);
      wasRemoved = true;
    }
    return wasRemoved;
  }

  public void delete()
  {
    type = null;
    note.clear();
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "serialNumber" + ":" + getSerialNumber()+ "]" + System.getProperties().getProperty("line.separator") +
            "  " + "status" + "=" + (getStatus() != null ? !getStatus().equals(this)  ? getStatus().toString().replaceAll("  ","    ") : "this" : "null") + System.getProperties().getProperty("line.separator") +
            "  " + "type = "+(getType()!=null?Integer.toHexString(System.identityHashCode(getType())):"null");
  }
}

