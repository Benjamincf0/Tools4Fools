/*PLEASE DO NOT EDIT THIS CODE*/
/*This code was generated using the UMPLE 1.37.1.8901.ebf0373b2 modeling language!*/

package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;


import java.util.*;

/**
 * USERS
 */
// line 4 "model.ump"
// line 172 "model.ump"
@Entity
public class Account
{

  //------------------------
  // MEMBER VARIABLES
  //------------------------

  //Account Attributes
  @Id
  @GeneratedValue
  private int id;
  @Column(unique = true)
  private String username;
  private String passwordHash;
  private String email;
  // Existing rows start at revision zero; changing credentials invalidates previous logins.
  @Column(nullable = false)
  @org.hibernate.annotations.ColumnDefault("0")
  private long authenticationVersion;

  public long getAuthenticationVersion() { return authenticationVersion; }

  public void invalidateSessions() { authenticationVersion++; }


  //Account Associations
  @OneToMany
  private List<UserRole> role;

  //------------------------
  // CONSTRUCTOR
  //------------------------

  public Account(String aUsername, String aPasswordHash, String aEmail)
  {
    username = aUsername;
    passwordHash = aPasswordHash;
    email = aEmail;
    role = new ArrayList<UserRole>();
  }

  public Account() {}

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

  public boolean setUsername(String aUsername)
  {
    boolean wasSet = false;
    username = aUsername;
    wasSet = true;
    return wasSet;
  }

  public boolean setPasswordHash(String aPasswordHash)
  {
    boolean wasSet = false;
    passwordHash = aPasswordHash;
    wasSet = true;
    return wasSet;
  }

  public boolean setEmail(String aEmail)
  {
    boolean wasSet = false;
    email = aEmail;
    wasSet = true;
    return wasSet;
  }

  public int getId()
  {
    return id;
  }

  public String getUsername()
  {
    return username;
  }

  @com.fasterxml.jackson.annotation.JsonIgnore
  public String getPasswordHash()
  {
    return passwordHash;
  }

  public String getEmail()
  {
    return email;
  }
  /* Code from template association_GetMany */
  public UserRole getRole(int index)
  {
    UserRole aRole = role.get(index);
    return aRole;
  }

  public List<UserRole> getRole()
  {
    List<UserRole> newRole = Collections.unmodifiableList(role);
    return newRole;
  }

  public int numberOfRole()
  {
    int number = role.size();
    return number;
  }

  public boolean hasRole()
  {
    boolean has = role.size() > 0;
    return has;
  }

  public int indexOfRole(UserRole aRole)
  {
    int index = role.indexOf(aRole);
    return index;
  }
  /* Code from template association_MinimumNumberOfMethod */
  public static int minimumNumberOfRole()
  {
    return 0;
  }
  /* Code from template association_MaximumNumberOfMethod */
  public static int maximumNumberOfRole()
  {
    return 3;
  }
  /* Code from template association_AddUnidirectionalOptionalN */
  public boolean addRole(UserRole aRole)
  {
    boolean wasAdded = false;
    // An account can have up to three roles, with no duplicates.
    if (role.contains(aRole)) { return false; }
    if (numberOfRole() < maximumNumberOfRole())
    {
      role.add(aRole);
      wasAdded = true;
    }
    return wasAdded;
  }

  public boolean removeRole(UserRole aRole)
  {
    boolean wasRemoved = false;
    if (role.contains(aRole))
    {
      role.remove(aRole);
      wasRemoved = true;
    }
    return wasRemoved;
  }
  /* Code from template association_SetUnidirectionalOptionalN */
  public boolean setRole(UserRole... newRole)
  {
    boolean wasSet = false;
    ArrayList<UserRole> verifiedRole = new ArrayList<UserRole>();
    for (UserRole aRole : newRole)
    {
      if (verifiedRole.contains(aRole))
      {
        continue;
      }
      verifiedRole.add(aRole);
    }

    // Check the new roles before replacing the current ones.
    if (verifiedRole.size() != newRole.length || verifiedRole.size() > maximumNumberOfRole())
    {
      return wasSet;
    }

    role.clear();
    role.addAll(verifiedRole);
    wasSet = true;
    return wasSet;
  }
  /* Code from template association_AddIndexControlFunctions */
  public boolean addRoleAt(UserRole aRole, int index)
  {  
    boolean wasAdded = false;
    if(addRole(aRole))
    {
      // Keep the position within the list bounds.
      if(index < 0 ) { index = 0; }
      if(index > numberOfRole()) { index = numberOfRole() - 1; }
      role.remove(aRole);
      role.add(index, aRole);
      wasAdded = true;
    }
    return wasAdded;
  }

  public boolean addOrMoveRoleAt(UserRole aRole, int index)
  {
    boolean wasAdded = false;
    if(role.contains(aRole))
    {
      // Keep the position within the list bounds.
      if(index < 0 ) { index = 0; }
      if(index > numberOfRole()) { index = numberOfRole() - 1; }
      role.remove(aRole);
      role.add(index, aRole);
      wasAdded = true;
    } 
    else 
    {
      wasAdded = addRoleAt(aRole, index);
    }
    return wasAdded;
  }

  public void delete()
  {
    role.clear();
  }


  public String toString()
  {
    return super.toString() + "["+
            "id" + ":" + getId()+ "," +
            "username" + ":" + getUsername()+ "," +
            "email" + ":" + getEmail()+ "]";
  }
}

