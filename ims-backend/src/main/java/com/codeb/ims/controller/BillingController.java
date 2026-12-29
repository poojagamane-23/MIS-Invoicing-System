package com.codeb.ims.controller;
import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import com.codeb.ims.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api")
public class BillingController {
    private final BillingService service;
    public BillingController(BillingService service){this.service=service;}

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
    @PatchMapping("/invoices/{id}/note")
    public Invoice updateInvoiceNote(@PathVariable String id,@Valid @RequestBody InvoiceNote r){return service.updateInvoiceNote(id,r);}
    @GetMapping("/reports/billing") public List<Map<String,Object>> report(){return service.billingReport();}
}
