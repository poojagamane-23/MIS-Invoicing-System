package com.codeb.ims.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name="brands",uniqueConstraints=@UniqueConstraint(name="uk_brands_number",columnNames="brand_id"))
public class Brand extends NamedEntity {
    // Retain the original string PK and FK to avoid breaking existing client records.
    @Column(name="brand_id")
    public Integer brandId;
    @Column(name="brand_name",length=50)
    public String brandName;
    @ManyToOne @JoinColumn(name="chain_id") @JsonIgnore
    public Chain chain;
    @Column(name="is_active",nullable=false,columnDefinition="boolean default true")
    public boolean isActive=true;
    @CreationTimestamp @Column(name="created_at",updatable=false)
    public LocalDateTime createdAt;
    @UpdateTimestamp @Column(name="updated_at")
    public LocalDateTime updatedAt;

    public String getChainId(){return chain==null?null:chain.id;}
    public Integer getChainNumber(){return chain==null?null:chain.chainId;}
    public String getCompanyName(){return chain==null?null:chain.companyName!=null?chain.companyName:chain.name;}
    public String getGroupId(){return chain==null?null:chain.getGroupId();}
    public String getGroupName(){return chain==null?null:chain.getGroupName();}
    public String getGstnNo(){return chain==null?null:chain.gstnNo;}
    public boolean getNeedsSetup(){return brandId==null||brandName==null||chain==null||chain.getNeedsSetup();}
}
