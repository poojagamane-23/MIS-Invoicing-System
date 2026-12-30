package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name="estimates",uniqueConstraints=@UniqueConstraint(name="uk_estimates_number",columnNames="estimated_id"))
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
    // Nullable for existing records; all new estimates receive these fields.
    @Column(name="estimated_id") public Integer estimatedId;
    @Column(name="group_name",length=50) public String groupName;
    @Column(name="brand_name",length=50) public String brandName;
    @Column(name="zone_name",length=50) public String zoneName;
    @Column(name="service",length=100) public String service;
    @Column(name="qty") public Integer qty;
    @Column(name="cost_per_unit",precision=15,scale=2) public BigDecimal costPerUnit;
    @Column(name="total_cost",precision=15,scale=2) public BigDecimal totalCost;
    @Column(name="delivery_date") public LocalDate deliveryDate;
    @Column(name="delivery_details",length=100) public String deliveryDetails;
    @CreationTimestamp @Column(name="created_at",updatable=false) public LocalDateTime createdAt;
    @UpdateTimestamp @Column(name="updated_at") public LocalDateTime updatedAt;
    public Integer getChainNumber(){return chain.chainId;}
    public String getCompanyName(){return chain.companyName==null?chain.name:chain.companyName;}
    public String getClientName(){return client.name;}
    public boolean getNeedsSetup(){return estimatedId==null||service==null||deliveryDate==null||groupName==null||brandName==null||zoneName==null;}
    public String getClientId(){return client.id;}
    public String getChainId(){return chain.id;}
}
