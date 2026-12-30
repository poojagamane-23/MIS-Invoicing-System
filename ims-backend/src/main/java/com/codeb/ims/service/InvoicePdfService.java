package com.codeb.ims.service;

import com.codeb.ims.entity.Invoice;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class InvoicePdfService {
    public String filename(Invoice i){return "invoice-"+(i.invoiceNo==null?i.id:i.invoiceNo)+".pdf";}
    private String text(Object o){return o==null||o.toString().isBlank()?"Not recorded":o.toString();}
    private String money(BigDecimal n){return n==null?"Not recorded":"INR "+n.toPlainString();}
    private String safe(PDType0Font font,String raw)throws IOException{
        StringBuilder b=new StringBuilder();
        for(int cp:raw.codePoints().toArray()){
            String value=Character.isISOControl(cp)?" ":new String(Character.toChars(cp));
            try{font.encode(value);b.append(value);}catch(IllegalArgumentException unsupported){b.append('?');}
        }
        return b.toString();
    }
    private List<String> wrap(PDType0Font font,String raw,float size,float width)throws IOException{
        String s=safe(font,raw);List<String> lines=new ArrayList<>();StringBuilder line=new StringBuilder();
        for(int cp:s.codePoints().toArray()){
            String c=new String(Character.toChars(cp));
            if(!line.isEmpty()&&font.getStringWidth(line+c)/1000*size>width){lines.add(line.toString());line.setLength(0);}
            line.append(c);
        }
        if(!line.isEmpty())lines.add(line.toString());return lines;
    }
    private float line(PDPageContentStream stream,PDType0Font font,String text,float size,float y)throws IOException{
        for(String part:wrap(font,text,size,485)){
            stream.beginText();stream.setFont(font,size);stream.newLineAtOffset(55,y);stream.showText(part);stream.endText();y-=size+5;
        }
        return y;
    }
    public byte[] render(Invoice i){
        try(PDDocument doc=new PDDocument();InputStream fontFile=getClass().getResourceAsStream("/fonts/DejaVuSans.ttf");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            PDPage page=new PDPage(PDRectangle.A4);doc.addPage(page);
            PDType0Font font=PDType0Font.load(doc,fontFile);
            doc.getDocumentInformation().setTitle("LedgerDesk "+filename(i));
            try(PDPageContentStream s=new PDPageContentStream(doc,page)){
                float y=785;
                y=line(s,font,"LedgerDesk | INVOICE",23,y);
                y=line(s,font,"Invoice no: "+text(i.invoiceNo==null?i.id:i.invoiceNo)+"    Status: "+text(i.status),12,y-8);
                y=line(s,font,"Estimate ID: "+text(i.estimatedId==null?i.getEstimateId():i.estimatedId),10,y);
                y=line(s,font,"Chain ID: "+text(i.getChainNumber()==null?i.getChainId():i.getChainNumber()),10,y);
                y=line(s,font,"Company: "+text(i.companyName),10,y);
                y=line(s,font,"Chain GSTIN: "+text(i.chainGstn),10,y);
                y=line(s,font,"Client: "+text(i.clientName),10,y-8);
                y=line(s,font,"Email: "+text(i.emailId==null?i.clientEmail:i.emailId),10,y);
                y=line(s,font,"Service: "+text(i.description),10,y-8);
                y=line(s,font,"Quantity: "+text(i.quantity)+"   Unit cost: "+money(i.rate),10,y);
                y=line(s,font,"Subtotal: "+money(i.subtotal),11,y-8);
                y=line(s,font,"GST ("+i.gst+"%): "+money(i.tax),11,y);
                y=line(s,font,"Amount payable: "+money(i.amount),12,y);
                BigDecimal received=i.amountPaid==null&&"Paid".equals(i.status)?i.amount:i.amountPaid;
                y=line(s,font,"Amount paid: "+money(received),12,y);
                y=line(s,font,"Balance: "+money(i.balance==null&&received!=null?i.amount.subtract(received):i.balance),12,y);
                y=line(s,font,"Payment date/time: "+text(i.dateOfPayment==null?i.date:i.dateOfPayment),10,y-8);
                y=line(s,font,"Expected service date: "+text(i.dateOfService),10,y);
                y=line(s,font,"Delivery details: "+text(i.deliveryDetails),10,y);
                line(s,font,"Demonstration invoice - not a statutory GST tax invoice.",9,y-14);
            }
            doc.save(out);return out.toByteArray();
        }catch(IOException|IllegalArgumentException ex){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not create invoice PDF");}
    }
}
