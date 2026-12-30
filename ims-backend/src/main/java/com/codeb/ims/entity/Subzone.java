package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="subzones")
public class Subzone extends NamedEntity {
    // Legacy zones may be unassigned until they are linked to their owning brand.
    @ManyToOne @JoinColumn(name="brand_id") @JsonIgnore
    public Brand brand;
    public String getBrandId(){return brand==null?null:brand.id;}
    public String getBrandName(){return brand==null?null:brand.name;}


}
