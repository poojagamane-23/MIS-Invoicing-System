package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="payroll", uniqueConstraints=@UniqueConstraint(columnNames={"employee_id","payroll_month"}))
public class Payroll extends BaseEntity {
    @ManyToOne(optional=false) @JoinColumn(name="employee_id",nullable=false) @JsonIgnore
    public Employee employee;
    @Column(name="payroll_month",nullable=false,length=7) public String month;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal basic;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal allowance;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal deduction;
    @Column(nullable=false,length=20) public String status;
    public String getEmployeeId(){return employee.id;}
    public BigDecimal getNet(){return basic.add(allowance).subtract(deduction);}
}
