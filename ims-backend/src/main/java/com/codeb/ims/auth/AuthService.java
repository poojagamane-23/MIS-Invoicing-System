package com.codeb.ims.auth;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import static com.codeb.ims.auth.AuthDtos.*;

@Service
public class AuthService implements UserDetailsService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final AuthMailService mail;
    private final SecureRandom random=new SecureRandom();
    public AuthService(UserAccountRepository users,PasswordEncoder passwords,AuthMailService mail){this.users=users;this.passwords=passwords;this.mail=mail;}
    static String normalize(String email){return email.trim().toLowerCase(Locale.ROOT);}
    @Override public UserDetails loadUserByUsername(String email){return users.findByEmail(normalize(email)).map(AccountPrincipal::new).orElseThrow(()->new UsernameNotFoundException("Invalid credentials"));}
    public static void validatePassword(String password){
        if(password==null||password.length()<8||password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be at least 8 characters and no more than 72 UTF-8 bytes.");
    }
    private String token(){byte[] bytes=new byte[32];random.nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
    private String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    private UserAccount create(Registration r){
        validatePassword(r.password());
        String email=normalize(r.email());
        if(users.existsByEmail(email))throw new ResponseStatusException(HttpStatus.CONFLICT,"Unable to create account with this email.");
        UserAccount u=new UserAccount();u.name=r.name().trim();u.email=email;u.passwordHash=passwords.encode(r.password());u.role=r.role();
        return u;
    }
    private void issueVerify(UserAccount u){
        String t=token();u.verifyHash=hash(t);u.verifyExpires=Instant.now().plus(Duration.ofHours(24));users.saveAndFlush(u);mail.send(u.email,"verify",t);
    }
    @Transactional public void register(Registration r){
        if(r.role()!=Role.SALES)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only an administrator can create admin accounts.");
        createAndSend(r);
    }
    @Transactional public UserResponse adminCreate(Registration r){return UserResponse.of(createAndSend(r));}
    private UserAccount createAndSend(Registration r){UserAccount u=create(r);issueVerify(u);return u;}
    @Transactional public void resend(String email){users.lockEmail(normalize(email)).filter(u->!u.verified&&u.active).ifPresent(this::issueVerify);}
    @Transactional public void verify(String t){
        UserAccount u=users.lockVerification(hash(t)).filter(x->x.verifyExpires!=null&&x.verifyExpires.isAfter(Instant.now()))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid or expired verification link."));
        u.verified=true;u.verifyHash=null;u.verifyExpires=null;
    }
    @Transactional public void forgot(String email){
        users.lockEmail(normalize(email)).filter(u->u.active&&u.verified).ifPresent(u->{
            String t=token();u.resetHash=hash(t);u.resetExpires=Instant.now().plus(Duration.ofMinutes(30));users.saveAndFlush(u);mail.send(u.email,"reset",t);
        });
    }
    @Transactional public void reset(ResetRequest r){
        validatePassword(r.password());
        UserAccount u=users.lockReset(hash(r.token())).filter(x->x.active&&x.resetExpires!=null&&x.resetExpires.isAfter(Instant.now()))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid or expired password reset link."));
        u.passwordHash=passwords.encode(r.password());u.resetHash=null;u.resetExpires=null;u.sessionVersion++;
    }
    public UserResponse me(Long id){return UserResponse.of(users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED)));}
    public List<UserResponse> list(){return users.findAll().stream().map(UserResponse::of).toList();}
    @Transactional public UserResponse setActive(Long id,boolean active,Long actor){
        if(id.equals(actor))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot disable your own account.");
        UserAccount u=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));
        if(u.active!=active){u.active=active;u.sessionVersion++;}
        return UserResponse.of(u);
    }
    @Transactional public void bootstrap(String email,String password){
        if(email.isBlank()&&password.isBlank())return;
        validatePassword(password);
        if(email.isBlank()||!email.contains("@"))throw new IllegalArgumentException("Set ADMIN_EMAIL and ADMIN_PASSWORD together.");
        if(users.existsByEmail(normalize(email)))return; // Never overwrite existing accounts or roles.
        UserAccount u=new UserAccount();u.name="Administrator";u.email=normalize(email);u.passwordHash=passwords.encode(password);u.role=Role.ADMIN;u.verified=true;
        users.save(u);
    }
}
