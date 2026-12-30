package com.codeb.ims.entity;
import jakarta.persistence.*;
@Entity
@Table(name="estimate_numbers")
public class EstimateNumber {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Integer id;
}
