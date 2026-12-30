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

    public BillingService(ClientRepository clients,SaleRepository sales,EstimateRepository estimates,PaymentRepository payments,InvoiceRepository invoices,EstimateNumberRepository estimateNumbers){
        this.clients=clients;this.sales=sales;this.estimates=estimates;this.payments=payments;this.invoices=invoices;this.estimateNumbers=estimateNumbers;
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
        else conflict(payments.existsByEstimate_Id(e.id),"An estimate with payments cannot be edited");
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
        return estimates.saveAndFlush(e);
    }
    public void deleteEstimate(String id){
        Estimate e=locked(id);conflict(payments.existsByEstimate_Id(id),"Cannot delete an estimate with recorded payments");
        estimates.delete(e);estimates.flush();
    }

    public List<Payment> listPayments(){return payments.findAll();}
    public Payment getPayment(String id){return find(payments,id);}
    public List<Invoice> listInvoices(){return invoices.findAll();}
    public Invoice getInvoice(String id){return find(invoices,id);}
    public Invoice updateInvoiceNote(String id,InvoiceNote r){Invoice invoice=find(invoices,id);invoice.note=r.note();return invoices.save(invoice);}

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

        if(r.amount().compareTo(remaining)==0){
            Invoice invoice=invoices.findByEstimate_Id(estimate.id).orElseGet(()->createInvoice(estimate,r.date()));
            // Link all previous partial payments as well.
            for(Payment old:previous){old.invoice=invoice;}
            payments.saveAll(previous);
            p.invoice=invoice;
        }
        return payments.saveAndFlush(p);
    }

    private Invoice createInvoice(Estimate e,java.time.LocalDate date){
        Invoice i=new Invoice();i.id=id("INV");i.estimate=e;i.client=e.client;i.chain=e.chain;
        i.clientName=e.client.name;i.clientEmail=e.client.email;i.clientGstin=e.client.gstin;
        i.date=date;i.description=e.description;i.quantity=e.quantity;i.rate=e.rate;i.gst=e.gst;
        i.subtotal=e.subtotal;i.tax=e.tax;i.amount=e.total;i.status="Paid";i.note="";
        return invoices.save(i);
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
