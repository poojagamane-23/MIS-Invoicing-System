package com.codeb.ims.entity;
import jakarta.persistence.*;
@Entity
@Table(name="invoice_numbers")
public class InvoiceNumber {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Integer id;
}
