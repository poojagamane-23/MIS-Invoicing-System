package com.codeb.ims.entity;
import jakarta.persistence.*;

@Entity
@Table(name="zone_numbers")
public class ZoneNumber {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Integer id;
}
