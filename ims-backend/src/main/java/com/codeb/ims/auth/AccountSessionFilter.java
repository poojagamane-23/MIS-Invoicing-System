package com.codeb.ims.auth;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class AccountSessionFilter extends OncePerRequestFilter {
    private final UserAccountRepository users;
    public AccountSessionFilter(UserAccountRepository users){this.users=users;}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if(authentication!=null&&authentication.getPrincipal() instanceof AccountPrincipal p){
            boolean valid=users.findById(p.id()).filter(u->u.active&&u.verified&&u.sessionVersion==p.version()).isPresent();
            if(!valid){
                SecurityContextHolder.clearContext();
                HttpSession session=req.getSession(false);if(session!=null)session.invalidate();
                res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"message\":\"Session expired. Please log in again.\"}");return;
            }
        }
        chain.doFilter(req,res);
    }
}
