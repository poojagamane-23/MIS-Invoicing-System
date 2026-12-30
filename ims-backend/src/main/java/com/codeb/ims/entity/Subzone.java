package com.codeb.ims.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name="subzones",uniqueConstraints=@UniqueConstraint(name="uk_subzones_number",columnNames="zone_id"))
public class Subzone extends NamedEntity {
    // Keep the existing string PK and FK used by earlier modules.
    @Column(name="zone_id")
    public Integer zoneId;
    @Column(name="zone_name",length=50)
    public String zoneName;
    // Nullable during migration only; new/updated zones require a brand.
    @ManyToOne @JoinColumn(name="brand_id") @JsonIgnore
    public Brand brand;
    @Column(name="is_active",nullable=false,columnDefinition="boolean default true")
    public boolean isActive=true;
    @CreationTimestamp @Column(name="created_at",updatable=false)
    public LocalDateTime createdAt;
    @UpdateTimestamp @Column(name="updated_at")
    public LocalDateTime updatedAt;

    public String getBrandId(){return brand==null?null:brand.id;}
    public Integer getBrandNumber(){return brand==null?null:brand.brandId;}
    public String getBrandName(){return brand==null?null:brand.name;}
    public String getChainId(){return brand==null?null:brand.getChainId();}
    public Integer getChainNumber(){return brand==null?null:brand.getChainNumber();}
    public String getCompanyName(){return brand==null?null:brand.getCompanyName();}
    public String getGroupId(){return brand==null?null:brand.getGroupId();}
    public String getGroupName(){return brand==null?null:brand.getGroupName();}
    public String getGstnNo(){return brand==null?null:brand.getGstnNo();}
    public boolean getNeedsSetup(){return zoneId==null||zoneName==null||brand==null||brand.getNeedsSetup();}
}
