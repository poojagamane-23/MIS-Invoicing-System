package com.codeb.ims.service;

import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import com.codeb.ims.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.time.*;
import static com.codeb.ims.service.ServiceSupport.*;

@Service
@Transactional
public class BillingService {
    private final ClientRepository clients;
    private final SaleRepository sales;
    private final EstimateRepository estimates;
    private final PaymentRepository payments;
    private final InvoiceRepository invoices;
    private final EstimateNumberRepository estimateNumbers;
    private final InvoiceNumberRepository invoiceNumbers;

    public BillingService(ClientRepository clients,SaleRepository sales,EstimateRepository estimates,PaymentRepository payments,InvoiceRepository invoices,EstimateNumberRepository estimateNumbers,InvoiceNumberRepository invoiceNumbers){
        this.clients=clients;this.sales=sales;this.estimates=estimates;this.payments=payments;this.invoices=invoices;this.estimateNumbers=estimateNumbers;this.invoiceNumbers=invoiceNumbers;
    }
    public List<Sale> listSales(){return sales.findAll();}
    public Sale getSale(String id){return find(sales,id);}
    public Sale saveSale(String existingId,SaleRequest r){
        Sale s=existingId==null?new Sale():find(sales,existingId);
        if(existingId==null)s.id=id("SL");
        s.client=find(clients,r.clientId());s.date=r.date();s.description=r.description();s.amount=r.amount();
        s.status=choice(r.status(),"Open","Confirmed","Cancelled");
        return sales.save(s);
    }
    public void deleteSale(String id){find(sales,id);sales.deleteById(id);sales.flush();}

    public List<Estimate> listEstimates(){return estimates.findAll();}
    public Estimate getEstimate(String id){return find(estimates,id);}
    private Estimate locked(String id){
        return estimates.findLocked(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Estimate not found"));
    }
    public Estimate saveEstimate(String existingId,EstimateRequest r){
        Estimate e=existingId==null?new Estimate():locked(existingId);
        if(existingId==null)e.id=id("EST");
        else if(payments.existsByEstimate_Id(e.id)){
            conflict(!e.client.id.equals(r.clientId())||!e.quantity.equals(r.quantity())||e.rate.compareTo(r.rate())!=0||!e.gst.equals(r.gst())||!e.date.equals(r.date()),
                "Client and financial amounts cannot change after payment; only service/delivery details and status may be updated");
            conflict(!e.chain.id.equals(e.client.clientChain.id),"Client chain changed since payment");
        }
        e.client=find(clients,r.clientId());
        // The chain is derived from the client, not trusted from the request.
        Client c=e.client;
        require(c.clientGroup.isActive && c.clientChain.isActive && c.clientBrand.isActive && c.clientSubzone.isActive
            && !c.clientSubzone.getNeedsSetup() && !c.clientBrand.getNeedsSetup() && !c.clientChain.getNeedsSetup(),
            "Select a client with an active, configured group, chain, brand and zone");
        require(c.clientGroup.id.equals(c.clientChain.getGroupId()) && c.clientChain.id.equals(c.clientBrand.getChainId())
            && c.clientBrand.id.equals(c.clientSubzone.getBrandId()), "Client hierarchy does not match; update the client first");
        require(c.clientGroup.name.length()<=50,"Group name must be 50 characters or fewer for estimates");
        require(!r.deliveryDate().isBefore(r.date()),"Delivery date cannot be before the estimate date");
        e.chain=c.clientChain;e.date=r.date();e.description=r.description().trim();
        e.quantity=r.quantity();e.rate=r.rate();e.gst=r.gst();
        e.groupName=c.clientGroup.name;e.brandName=c.clientBrand.brandName;e.zoneName=c.clientSubzone.zoneName;
        e.service=e.description;e.qty=e.quantity;e.costPerUnit=e.rate;
        e.deliveryDate=r.deliveryDate();e.deliveryDetails=r.deliveryDetails()==null?"":r.deliveryDetails().trim();
        if(e.estimatedId==null)e.estimatedId=estimateNumbers.saveAndFlush(new EstimateNumber()).id;
        require(Set.of(0,5,12,18,28).contains(e.gst),"Unsupported GST rate");
        e.status=choice(r.status(),"Draft","Sent","Accepted");
        e.subtotal=e.rate.multiply(BigDecimal.valueOf(e.quantity)).setScale(2,RoundingMode.HALF_UP);
        e.tax=e.subtotal.multiply(BigDecimal.valueOf(e.gst)).divide(BigDecimal.valueOf(100),2,RoundingMode.HALF_UP);
        e.total=e.subtotal.add(e.tax);e.totalCost=e.subtotal;
        Estimate saved=estimates.saveAndFlush(e);
        if(invoices.findByEstimate_Id(e.id).isPresent()){
            List<Payment> recorded=payments.findByEstimate_Id(e.id);
            if(!recorded.isEmpty())syncInvoice(saved,recorded);
        }
        return saved;
    }
    public void deleteEstimate(String id){
        Estimate e=locked(id);conflict(payments.existsByEstimate_Id(id),"Cannot delete an estimate with recorded payments");
        estimates.delete(e);estimates.flush();
    }

    public List<Payment> listPayments(){return payments.findAll();}
    public Payment getPayment(String id){return find(payments,id);}
    public List<Invoice> listInvoices(){return invoices.findAll();}
    public Invoice getInvoice(String id){return find(invoices,id);}
    public Invoice updateInvoiceEmail(String id,InvoiceEmail r){
        Invoice initial=find(invoices,id);locked(initial.estimate.id);
        Invoice invoice=find(invoices,id);invoice.emailId=r.emailId().trim();return invoices.saveAndFlush(invoice);
    }
    public Invoice generateInvoice(String estimateId,InvoiceEmail r){
        Estimate e=locked(estimateId);
        List<Payment> recorded=payments.findByEstimate_Id(e.id);
        require(!recorded.isEmpty(),"Record a partial or full payment before generating an invoice");
        Invoice invoice=syncInvoice(e,recorded);
        invoice.emailId=r.emailId().trim();return invoices.saveAndFlush(invoice);
    }
    public void deleteInvoice(String id){
        Invoice initial=find(invoices,id);Estimate e=locked(initial.estimate.id);
        Invoice invoice=find(invoices,id);
        List<Payment> recorded=payments.findByEstimate_Id(e.id);
        for(Payment p:recorded){if(p.invoice!=null&&id.equals(p.invoice.id))p.invoice=null;}
        payments.saveAll(recorded);payments.flush();
        invoices.delete(invoice);invoices.flush();
    }

    public BigDecimal amountPaid(String estimateId){
        return payments.findByEstimate_Id(estimateId).stream().map(p->p.amount).reduce(BigDecimal.ZERO,BigDecimal::add);
    }

    // One transaction for the payment, invoice and all invoice-payment relationships.
    public Payment recordPayment(PaymentRequest r){
        Estimate estimate=locked(r.estimateId());
        conflict(payments.existsByReference(r.reference().trim()),"Payment reference already exists");
        String method=choice(r.method(),"UPI","Bank Transfer","Card","Cash","Cheque");
        List<Payment> previous=payments.findByEstimate_Id(estimate.id);
        BigDecimal paid=previous.stream().map(p->p.amount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal remaining=estimate.total.subtract(paid);
        require(r.amount().compareTo(remaining)<=0,"Payment exceeds the outstanding balance");
        require(r.amount().signum()>0,"Payment must be positive");
        Payment p=new Payment();p.id=id("PAY");p.estimate=estimate;p.date=r.date();p.amount=r.amount();
        p.method=method;p.reference=r.reference().trim();

        p.paidAt=LocalDateTime.of(r.date(),r.paymentTime()==null?LocalTime.MIDNIGHT:r.paymentTime());
        payments.saveAndFlush(p);
        List<Payment> all=new ArrayList<>(previous);all.add(p);
        syncInvoice(estimate,all);
        return p;
    }

    // One cumulative invoice per estimate. Additional payments update the balance.
    private Invoice syncInvoice(Estimate e,List<Payment> recorded){
        Invoice i=invoices.findByEstimate_Id(e.id).orElseGet(()->{
            Invoice created=new Invoice();created.id=id("INV");created.estimate=e;
            created.note="";return created;
        });
        if(i.invoiceNo==null){
            int n=invoiceNumbers.saveAndFlush(new InvoiceNumber()).id;
            require(n<=9000,"Four-digit invoice numbers exhausted; contact administrator");
            i.invoiceNumericId=n;i.invoiceNo=n+999;
        }
        if(e.estimatedId==null)e.estimatedId=estimateNumbers.saveAndFlush(new EstimateNumber()).id;
        i.client=e.client;i.chain=e.chain;i.estimatedId=e.estimatedId;
        i.clientName=e.client.name;i.clientEmail=e.client.email;i.clientGstin=e.client.gstin;
        i.companyName=e.chain.companyName==null?e.chain.name:e.chain.companyName;
        i.chainGstn=e.chain.gstnNo;
        if(i.emailId==null&&e.client.email!=null&&e.client.email.length()<=50)i.emailId=e.client.email;
        i.description=e.description;i.serviceDetails=e.description.length()<=100?e.description:e.description.substring(0,100);
        i.quantity=e.quantity;i.qty=e.quantity;i.rate=e.rate;i.costPerQty=e.rate;i.gst=e.gst;
        i.subtotal=e.subtotal;i.tax=e.tax;i.amount=e.total;i.amountPayable=e.total;
        i.amountPaid=recorded.stream().map(p->p.amount).reduce(BigDecimal.ZERO,BigDecimal::add);
        i.balance=e.total.subtract(i.amountPaid);
        i.status=i.balance.signum()==0?"Paid":"Partial";
        i.dateOfPayment=recorded.stream().map(p->p.paidAt==null?p.date.atStartOfDay():p.paidAt).max(LocalDateTime::compareTo).orElseThrow();
        i.date=i.dateOfPayment.toLocalDate();i.dateOfService=e.deliveryDate;i.deliveryDetails=e.deliveryDetails;
        Invoice saved=invoices.saveAndFlush(i);
        for(Payment p:recorded)p.invoice=saved;
        payments.saveAll(recorded);payments.flush();
        return saved;
    }

    public List<Map<String,Object>> billingReport(){
        List<Map<String,Object>> result=new ArrayList<>();
        for(Estimate e:estimates.findAll()){
            BigDecimal received=amountPaid(e.id);BigDecimal remaining=e.total.subtract(received);
            Map<String,Object> row=new LinkedHashMap<>();
            row.put("estimateId",e.id);row.put("clientId",e.client.id);row.put("chainId",e.chain.id);
            row.put("total",e.total);row.put("paid",received);row.put("balance",remaining);
            row.put("paymentStatus",remaining.signum()==0?"Paid":received.signum()>0?"Partial":"Pending");
            result.add(row);
        }
        return result;
    }
}
