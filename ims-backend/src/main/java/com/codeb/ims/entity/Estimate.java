package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="estimates")
public class Estimate extends BaseEntity {
    @ManyToOne(optional=false) @JoinColumn(name="client_id", nullable=false) @JsonIgnore
    public Client client;
    @ManyToOne(optional=false) @JoinColumn(name="chain_id", nullable=false) @JsonIgnore
    public Chain chain;
    @Column(nullable=false) public LocalDate date;
    @Column(nullable=false,length=500) public String description;
    @Column(nullable=false) public Integer quantity;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal rate;
    @Column(nullable=false) public Integer gst;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal subtotal;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal tax;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal total;
    @Column(nullable=false,length=20) public String status;
    public String getClientId(){return client.id;}
    public String getChainId(){return chain.id;}
}
