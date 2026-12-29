package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="clients")
public class Client extends BaseEntity {
    @Column(nullable=false, length=150) public String name;
    @Column(nullable=false, length=254) public String email;
    @Column(nullable=false, length=30) public String phone;
    @Column(length=15) public String gstin;
    @Column(length=250) public String organization;
    @Column(length=500) public String address;
    @ManyToOne(optional=false) @JoinColumn(name="group_id", nullable=false) @JsonIgnore
    public ClientGroup clientGroup;
    @ManyToOne(optional=false) @JoinColumn(name="chain_id", nullable=false) @JsonIgnore
    public Chain clientChain;
    @ManyToOne(optional=false) @JoinColumn(name="brand_id", nullable=false) @JsonIgnore
    public Brand clientBrand;
    @ManyToOne(optional=false) @JoinColumn(name="subzone_id", nullable=false) @JsonIgnore
    public Subzone clientSubzone;
    public String getGroup(){return clientGroup.id;}
    public String getChain(){return clientChain.id;}
    public String getBrand(){return clientBrand.id;}
    public String getSubzone(){return clientSubzone.id;}
}
