package com.codeb.ims.auth;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service
public class AuthMailService {
    private final JavaMailSender sender;
    private final String mode,from,frontend;
    public AuthMailService(JavaMailSender sender,@Value("${app.mail.mode}") String mode,
        @Value("${app.mail.from}") String from,@Value("${app.frontend-url}") String frontend){
        this.sender=sender;this.mode=mode;this.from=from;this.frontend=frontend.replaceAll("/+$","");
        if(!mode.equals("console")&&!mode.equals("smtp"))throw new IllegalArgumentException("MAIL_MODE must be console or smtp");
    }
    public void send(String email,String purpose,String token){
        String link=frontend+"/#"+purpose+"?token="+token;
        String subject=purpose.equals("verify")?"Verify your LedgerDesk email":"Reset your LedgerDesk password";
        if(mode.equals("console")){
            // Local development only. Never use console mode in production.
            System.out.println("[LOCAL EMAIL PREVIEW] "+subject+" for "+email+": "+link);
            return;
        }
        SimpleMailMessage msg=new SimpleMailMessage();msg.setTo(email);msg.setFrom(from);msg.setSubject(subject);
        msg.setText("Open this one-time link: "+link+"\nIf you did not request this, ignore this email.");
        try{sender.send(msg);}catch(org.springframework.mail.MailException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Email delivery is temporarily unavailable");}
    }
}
