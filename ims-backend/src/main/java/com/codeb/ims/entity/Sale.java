package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="sales")
public class Sale extends BaseEntity {
    @ManyToOne(optional=false) @JoinColumn(name="client_id", nullable=false) @JsonIgnore
    public Client client;
    @Column(nullable=false) public LocalDate date;
    @Column(nullable=false,length=500) public String description;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal amount;
    @Column(nullable=false,length=20) public String status;
    public String getClientId(){return client.id;}
}
