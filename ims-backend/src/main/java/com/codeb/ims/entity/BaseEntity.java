package com.codeb.ims.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@MappedSuperclass
public abstract class BaseEntity {
    @Id
    @Column(length = 48)
    public String id;

    @Version
    @JsonIgnore
    public Long version;
}
