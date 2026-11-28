package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;

import com.fasterxml.jackson.annotation.JsonCreator;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;

public class ToolNoteResponseDto {

  private int id;
  private Date date;
  private String contents;
  private ToolCondition conditionObserved;
  private int authorId;
  private String authorUsername;

  // Without this, Jackson builds the DTO through its entity constructor when reading JSON.
  @JsonCreator
  public ToolNoteResponseDto() {
  }

  public ToolNoteResponseDto(ToolNote note) {
    this(note, null);
  }

  public ToolNoteResponseDto(ToolNote note, String authorUsername) {
    this.id = note.getId();
    this.date = note.getDate();
    this.contents = note.getContents();
    this.conditionObserved = note.getConditionObserved();
    this.authorId = note.getAuthor().getId();
    this.authorUsername = authorUsername;
  }

  public int getId() {
    return id;
  }

  public Date getDate() {
    return date;
  }

  public String getContents() {
    return contents;
  }

  public ToolCondition getConditionObserved() {
    return conditionObserved;
  }

  public int getAuthorId() {
    return authorId;
  }

  public String getAuthorUsername() {
    return authorUsername;
  }
}
