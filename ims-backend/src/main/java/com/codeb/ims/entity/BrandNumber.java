package com.codeb.ims.entity;
import jakarta.persistence.*;

@Entity
@Table(name="brand_numbers")
public class BrandNumber {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Integer id;
}
