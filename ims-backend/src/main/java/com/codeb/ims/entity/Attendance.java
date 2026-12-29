package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="attendance", uniqueConstraints=@UniqueConstraint(columnNames={"employee_id","date"}))
public class Attendance extends BaseEntity {
    @ManyToOne(optional=false) @JoinColumn(name="employee_id",nullable=false) @JsonIgnore
    public Employee employee;
    @Column(nullable=false) public LocalDate date;
    @Column(nullable=false,length=20) public String status;
    public String getEmployeeId(){return employee.id;}
}
