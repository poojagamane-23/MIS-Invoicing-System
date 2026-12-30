package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="payments")
public class Payment extends BaseEntity {
    @ManyToOne(optional=false) @JoinColumn(name="estimate_id",nullable=false) @JsonIgnore
    public Estimate estimate;
    // Partial and full payments link to the cumulative invoice; nullable after invoice deletion.
    @ManyToOne @JoinColumn(name="invoice_id") @JsonIgnore
    public Invoice invoice;
    @Column(nullable=false) public LocalDate date;
    @Column(nullable=false,precision=15,scale=2) public BigDecimal amount;
    @Column(nullable=false,length=30) public String method;
    @Column(nullable=false,unique=true,length=100) public String reference;
    @Column(name="paid_at") public LocalDateTime paidAt;
    public String getEstimateId(){return estimate.id;}
    public String getInvoiceId(){return invoice==null?null:invoice.id;}
}
