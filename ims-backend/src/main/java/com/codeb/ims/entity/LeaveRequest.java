package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="leave_requests")
public class LeaveRequest extends BaseEntity {
    @ManyToOne(optional=false) @JoinColumn(name="employee_id",nullable=false) @JsonIgnore
    public Employee employee;
    @Column(name="from_date",nullable=false) public LocalDate from;
    @Column(name="to_date",nullable=false) public LocalDate to;
    @Column(nullable=false,length=500) public String reason;
    @Column(nullable=false,length=20) public String status;
    public String getEmployeeId(){return employee.id;}
}
