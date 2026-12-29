package com.codeb.ims.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="client_groups", uniqueConstraints=@UniqueConstraint(name="uk_client_groups_name",columnNames="name"))
public class ClientGroup extends NamedEntity {
    @Column(name="is_active",nullable=false,columnDefinition="boolean default true")
    public boolean isActive=true;

    @ManyToOne @JoinColumn(name="chain_id") @JsonIgnore
    public Chain chain;
    @ManyToOne @JoinColumn(name="subzone_id") @JsonIgnore
    public Subzone subzone;
    public String getChainId(){return chain==null?null:chain.id;}
    public String getSubzoneId(){return subzone==null?null:subzone.id;}
}
