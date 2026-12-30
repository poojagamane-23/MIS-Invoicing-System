package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="invoices",uniqueConstraints={@UniqueConstraint(name="uk_invoice_no",columnNames="invoice_no"),@UniqueConstraint(name="uk_invoice_numeric_id",columnNames="invoice_numeric_id")})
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
    // New fields are nullable only for legacy rows; preserve all original relationships.
    @Column(name="invoice_numeric_id") public Integer invoiceNumericId;
    @Column(name="invoice_no") public Integer invoiceNo;
    @Column(name="estimated_id") public Integer estimatedId;
    @Column(name="service_details",length=100) public String serviceDetails;
    @Column(name="qty") public Integer qty;
    @Column(name="cost_per_qty",precision=15,scale=2) public BigDecimal costPerQty;
    @Column(name="amount_payable",precision=15,scale=2) public BigDecimal amountPayable;
    @Column(name="amount_paid",precision=15,scale=2) public BigDecimal amountPaid;
    @Column(name="balance",precision=15,scale=2) public BigDecimal balance;
    @Column(name="date_of_payment") public LocalDateTime dateOfPayment;
    @Column(name="date_of_service") public LocalDate dateOfService;
    @Column(name="delivery_details",length=100) public String deliveryDetails;
    @Column(name="email_id",length=50) public String emailId;
    @Column(name="company_name",length=255) public String companyName;
    @Column(name="chain_gstn",length=15) public String chainGstn;
    public Integer getChainNumber(){return chain.chainId;}
    public String getEstimateId(){return estimate.id;}
    public String getClientId(){return client.id;}
    public String getChainId(){return chain.id;}
}
