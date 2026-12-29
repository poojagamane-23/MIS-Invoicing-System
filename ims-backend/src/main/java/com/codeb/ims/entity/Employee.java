package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="employees")
public class Employee extends BaseEntity {
    @Column(nullable=false,length=150) public String name;
    @Column(nullable=false,unique=true,length=254) public String email;
    @Column(nullable=false,length=50) public String department;
    @Column(nullable=false,length=100) public String designation;
    @Column(nullable=false,length=20) public String status;
}
