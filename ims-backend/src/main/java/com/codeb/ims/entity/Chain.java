package com.codeb.ims.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name="chains",uniqueConstraints={
 @UniqueConstraint(name="uk_chains_number",columnNames="chain_id"),
 @UniqueConstraint(name="uk_chains_gstn",columnNames="gstn_no")
})
@AttributeOverride(name="name",column=@Column(name="name",nullable=false,length=255))
public class Chain extends NamedEntity {
    // Preserve the existing string PK (id) used by billing and customer foreign keys.
    @Column(name="chain_id")
    public Integer chainId;
    @Column(name="company_name",length=255)
    public String companyName;
    @Column(name="gstn_no",length=15)
    public String gstnNo;
    @ManyToOne @JoinColumn(name="group_id") @JsonIgnore
    public ClientGroup customerGroup;
    @Column(name="is_active",nullable=false,columnDefinition="boolean default true")
    public boolean isActive=true;
    @CreationTimestamp @Column(name="created_at",updatable=false)
    public LocalDateTime createdAt;
    @UpdateTimestamp @Column(name="updated_at")
    public LocalDateTime updatedAt;

    public String getGroupId(){return customerGroup==null?null:customerGroup.id;}
    public String getGroupName(){return customerGroup==null?null:customerGroup.name;}
    public boolean getNeedsSetup(){return chainId==null||companyName==null||gstnNo==null||customerGroup==null;}
}
