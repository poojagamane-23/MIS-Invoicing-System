package com.codeb.ims.service;

import com.codeb.ims.entity.Invoice;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

@Service
public class InvoiceDeliveryService {
    private final InvoicePdfService pdf;
    private final JavaMailSender mail;
    private final ObjectMapper json;
    private final String mode,from,key;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    public InvoiceDeliveryService(InvoicePdfService pdf,JavaMailSender mail,ObjectMapper json,
        @Value("${app.invoice.mail-mode:console}") String mode,
        @Value("${app.invoice.mail-from}") String from,
        @Value("${app.invoice.brevo-key:}") String key){
        this.pdf=pdf;this.mail=mail;this.json=json;this.mode=mode;this.from=from;this.key=key;
    }
    public record Delivery(String status,String message){}
    // Called after the invoice database transaction has committed. Email failures never roll back payments.
    public Delivery send(Invoice i){
        if("console".equals(mode))return new Delivery("PREVIEW","Invoice saved. Email preview mode; no real email was sent.");
        if(i.emailId==null)return new Delivery("FAILED","Set a valid recipient email before sending.");
        try{
            byte[] attachment=pdf.render(i);String filename=pdf.filename(i);
            String subject="LedgerDesk invoice "+i.invoiceNo;
            String body="Please find your invoice attached. Payment and remaining balance are shown on the PDF.";
            if("smtp".equals(mode)){
                var msg=mail.createMimeMessage();var helper=new MimeMessageHelper(msg,true,"UTF-8");
                helper.setFrom(from);helper.setTo(i.emailId);helper.setSubject(subject);helper.setText(body);
                helper.addAttachment(filename,new ByteArrayResource(attachment),"application/pdf");mail.send(msg);
            }else if("brevo".equals(mode)){
                if(key.isBlank())return new Delivery("FAILED","Email API key is not configured.");
                var content=Map.of("sender",Map.of("email",from),"to",List.of(Map.of("email",i.emailId)),
                    "subject",subject,"htmlContent","<p>"+body+"</p>",
                    "attachment",List.of(Map.of("name",filename,"content",Base64.getEncoder().encodeToString(attachment))));
                var req=HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(15)).header("api-key",key).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(content))).build();
                var res=http.send(req,HttpResponse.BodyHandlers.discarding());
                if(res.statusCode()<200||res.statusCode()>=300)return new Delivery("FAILED","Email provider rejected the request. Check sender and API settings.");
            }else return new Delivery("FAILED","Invoice email mode is not configured correctly.");
            return new Delivery("SENT","Email accepted by the provider. Check the recipient inbox for delivery.");
        }catch(InterruptedException ex){Thread.currentThread().interrupt();return new Delivery("FAILED","Email delivery was interrupted; retry if necessary.");}
        catch(Exception ex){return new Delivery("FAILED","Invoice saved. Email could not be sent; check email settings and retry.");}
    }
}
