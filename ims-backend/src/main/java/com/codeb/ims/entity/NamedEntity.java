package com.codeb.ims.entity;
import jakarta.persistence.*;
@MappedSuperclass
public abstract class NamedEntity extends BaseEntity {
    @Column(nullable=false, length=150)
    public String name;
    @Column(length=500)
    public String description;
}
