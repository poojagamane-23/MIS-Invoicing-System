package com.codeb.ims.controller;
import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import com.codeb.ims.service.BillingService;
import com.codeb.ims.service.InvoicePdfService;
import com.codeb.ims.service.InvoiceDeliveryService;
import org.springframework.http.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api")
public class BillingController {
    private final BillingService service;
    private final InvoicePdfService pdf;
    private final InvoiceDeliveryService delivery;
    public BillingController(BillingService service,InvoicePdfService pdf,InvoiceDeliveryService delivery){this.service=service;this.pdf=pdf;this.delivery=delivery;}

    @GetMapping("/sales") public List<Sale> sales(){return service.listSales();}
    @GetMapping("/sales/{id}") public Sale sale(@PathVariable String id){return service.getSale(id);}
    @PostMapping("/sales") @ResponseStatus(HttpStatus.CREATED)
    public Sale createSale(@Valid @RequestBody SaleRequest r){return service.saveSale(null,r);}
    @PutMapping("/sales/{id}") public Sale updateSale(@PathVariable String id,@Valid @RequestBody SaleRequest r){return service.saveSale(id,r);}
    @DeleteMapping("/sales/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSale(@PathVariable String id){service.deleteSale(id);}

    @GetMapping("/estimates") public List<Estimate> estimates(){return service.listEstimates();}
    @GetMapping("/estimates/{id}") public Estimate estimate(@PathVariable String id){return service.getEstimate(id);}
    @PostMapping("/estimates") @ResponseStatus(HttpStatus.CREATED)
    public Estimate createEstimate(@Valid @RequestBody EstimateRequest r){return service.saveEstimate(null,r);}
    @PutMapping("/estimates/{id}") public Estimate updateEstimate(@PathVariable String id,@Valid @RequestBody EstimateRequest r){return service.saveEstimate(id,r);}
    @DeleteMapping("/estimates/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEstimate(@PathVariable String id){service.deleteEstimate(id);}

    @GetMapping("/payments") public List<Payment> payments(){return service.listPayments();}
    @GetMapping("/payments/{id}") public Payment payment(@PathVariable String id){return service.getPayment(id);}
    @PostMapping("/payments") @ResponseStatus(HttpStatus.CREATED)
    public Payment createPayment(@Valid @RequestBody PaymentRequest r){return service.recordPayment(r);}

    @GetMapping("/invoices") public List<Invoice> invoices(){return service.listInvoices();}
    @GetMapping("/invoices/{id}") public Invoice invoice(@PathVariable String id){return service.getInvoice(id);}
    @PostMapping("/estimates/{id}/invoice")
    public Map<String,Object> generate(@PathVariable String id,@Valid @RequestBody InvoiceEmail r){
        Invoice i=service.generateInvoice(id,r);
        return Map.of("invoice",i,"email",delivery.send(i));
    }
    @PatchMapping("/invoices/{id}/email")
    public Invoice updateEmail(@PathVariable String id,@Valid @RequestBody InvoiceEmail r){return service.updateInvoiceEmail(id,r);}
    @PostMapping("/invoices/{id}/send")
    public InvoiceDeliveryService.Delivery resend(@PathVariable String id){return delivery.send(service.getInvoice(id));}
    @GetMapping(value="/invoices/{id}/pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> download(@PathVariable String id){
        Invoice i=service.getInvoice(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\""+pdf.filename(i)+"\"")
            .header(HttpHeaders.CACHE_CONTROL,"no-store").body(pdf.render(i));
    }
    @DeleteMapping("/invoices/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInvoice(@PathVariable String id){service.deleteInvoice(id);}
    @GetMapping("/reports/billing") public List<Map<String,Object>> report(){return service.billingReport();}
}
