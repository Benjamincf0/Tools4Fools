package ca.mcgill.ecse321.hardwarestoremanagement.model;

import jakarta.persistence.*;

/** A paid seat in a workshop. A customer can hold at most one seat per workshop. */
@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"customer_id", "workshop_id"}))
public class WorkshopRegistration {
  @Id @GeneratedValue private int id;
  @ManyToOne(optional=false) private Customer customer;
  @ManyToOne(optional=false) private Workshop workshop;
  @OneToOne(optional=false) private Payment payment;
  private java.sql.Date completedAt;
  protected WorkshopRegistration() {}
  public WorkshopRegistration(Customer customer, Workshop workshop, Payment payment) {
    this.customer=customer; this.workshop=workshop; this.payment=payment;
  }
  public int getId() { return id; }
  public Customer getCustomer() { return customer; }
  public Workshop getWorkshop() { return workshop; }
  public Payment getPayment() { return payment; }
  public java.sql.Date getCompletedAt() { return completedAt; }
  public void setCompletedAt(java.sql.Date completedAt) { this.completedAt = completedAt; }
}
