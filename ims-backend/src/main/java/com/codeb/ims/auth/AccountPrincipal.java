package com.codeb.ims.auth;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.io.Serializable;
import java.util.*;
public class AccountPrincipal implements UserDetails, CredentialsContainer, Serializable {
    private final Long id;
    private final String email;
    private String password;
    private final Role role;
    private final boolean enabled;
    private final long version;
    public AccountPrincipal(UserAccount u){id=u.id;email=u.email;password=u.passwordHash;role=u.role;enabled=u.active&&u.verified;version=u.sessionVersion;}
    public Long id(){return id;}
    public long version(){return version;}
    @Override public String getUsername(){return email;}
    @Override public String getPassword(){return password;}
    @Override public boolean isEnabled(){return enabled;}
    @Override public Collection<? extends GrantedAuthority> getAuthorities(){return List.of(new SimpleGrantedAuthority("ROLE_"+role.name()));}
    @Override public void eraseCredentials(){password=null;}
}
