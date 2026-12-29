package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="brands")
public class Brand extends NamedEntity {
    @ManyToOne @JoinColumn(name="chain_id") @JsonIgnore
    public Chain chain;
    public String getChainId(){return chain==null?null:chain.id;}
}
