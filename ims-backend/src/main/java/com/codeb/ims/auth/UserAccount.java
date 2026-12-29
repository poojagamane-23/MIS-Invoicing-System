package com.codeb.ims.auth;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="users")
public class UserAccount {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Column(nullable=false,length=150) public String name;
    @Column(nullable=false,unique=true,length=254) public String email;
    @Column(nullable=false,length=100) public String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) public Role role;
    @Column(nullable=false) public boolean verified;
    @Column(nullable=false) public boolean active=true;
    @Column(nullable=false) public long sessionVersion=0;
    @Column(nullable=false) public Instant createdAt=Instant.now();
    @Column(length=64,unique=true) public String verifyHash;
    public Instant verifyExpires;
    @Column(length=64,unique=true) public String resetHash;
    public Instant resetExpires;
    @Version public Long version;
}
