package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="invoices")
public class Invoice extends BaseEntity {
    @OneToOne(optional=false) @JoinColumn(name="estimate_id",nullable=false,unique=true) @JsonIgnore
    public Estimate estimate;
    @ManyToOne(optional=false) @JoinColumn(name="client_id",nullable=false) @JsonIgnore
    public Client client;
    @ManyToOne(optional=false) @JoinColumn(name="chain_id",nullable=false) @JsonIgnore
    public Chain chain;
    @Column(nullable=false,length=150) public String clientName;
    @Column(nullable=false,length=254) public String clientEmail;
    @Column(length=15) public String clientGstin;
    @Column(nullable=false) public LocalDate date;
    @Column(nullable=false,length=500) public String description;
    @Column(nullable=false) public Integer quantity;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal rate;
    @Column(nullable=false) public Integer gst;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal subtotal;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal tax;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal amount;
    @Column(nullable=false,length=20) public String status;
    @Column(length=1000) public String note;
    public String getEstimateId(){return estimate.id;}
    public String getClientId(){return client.id;}
    public String getChainId(){return chain.id;}
}
