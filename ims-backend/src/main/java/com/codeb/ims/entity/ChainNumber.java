package com.codeb.ims.entity;
import jakarta.persistence.*;

// Transactional database-generated allocator; avoids max(id)+1 races.
@Entity
@Table(name="chain_numbers")
public class ChainNumber {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Integer id;
}
