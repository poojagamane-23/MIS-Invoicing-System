package com.codeb.ims.auth;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.security.authentication.*;
import org.springframework.security.core.context.*;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static com.codeb.ims.auth.AuthDtos.*;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;private final AuthenticationManager manager;private final SecurityContextRepository contexts;
    private final AttemptLimiter limiter=new AttemptLimiter();
    public AuthController(AuthService service,AuthenticationManager manager,SecurityContextRepository contexts){this.service=service;this.manager=manager;this.contexts=contexts;}
    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public Map<String,String> register(@Valid @RequestBody Registration r,HttpServletRequest req){
        limiter.check("register:"+req.getRemoteAddr(),10);service.register(r);return Map.of("message","Registration completed. Verify your email before signing in.");
    }
    @PostMapping("/login") public UserResponse login(@Valid @RequestBody Login r,HttpServletRequest req,HttpServletResponse res){
        limiter.check("login-ip:"+req.getRemoteAddr(),30);limiter.check("login-email:"+AuthService.normalize(r.email()),10);
        try{
            var a=manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(AuthService.normalize(r.email()),r.password()));
            req.getSession(true);req.changeSessionId();var c=SecurityContextHolder.createEmptyContext();c.setAuthentication(a);SecurityContextHolder.setContext(c);contexts.saveContext(c,req,res);new org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository().saveToken(null,req,res);
            limiter.clear("login-email:"+AuthService.normalize(r.email()));
            return service.me(((AccountPrincipal)a.getPrincipal()).id());
        }catch(AuthenticationException e){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials, unverified email, or disabled account.");}
    }
    @PostMapping("/verify") public Map<String,String> verify(@Valid @RequestBody TokenRequest r){service.verify(r.token());return Map.of("message","Email verified. You can now sign in.");}
    @PostMapping("/resend") public Map<String,String> resend(@Valid @RequestBody EmailRequest r,HttpServletRequest req){
        limiter.check("resend:"+req.getRemoteAddr(),10);limiter.check("resend-email:"+AuthService.normalize(r.email()),3);service.resend(r.email());return Map.of("message","If eligible, a verification link has been sent.");
    }
    @PostMapping("/forgot") public Map<String,String> forgot(@Valid @RequestBody EmailRequest r,HttpServletRequest req){
        limiter.check("forgot:"+req.getRemoteAddr(),10);limiter.check("forgot-email:"+AuthService.normalize(r.email()),3);service.forgot(r.email());return Map.of("message","If the account is eligible, a reset link has been sent.");
    }
    @PostMapping("/reset") public Map<String,String> reset(@Valid @RequestBody ResetRequest r,HttpServletRequest req){
        limiter.check("reset:"+req.getRemoteAddr(),15);service.reset(r);return Map.of("message","Password reset. Sign in with your new password.");
    }
    @GetMapping("/me") public UserResponse me(@AuthenticationPrincipal AccountPrincipal p){return service.me(p.id());}
}
