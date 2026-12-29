package com.codeb.ims.controller;

import com.codeb.ims.service.BillingService;
import com.codeb.ims.service.CustomerService;
import com.codeb.ims.service.HrService;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final CustomerService customers;
    private final BillingService billing;
    private final HrService hr;
    public DashboardController(CustomerService customers,BillingService billing,HrService hr){
        this.customers=customers;this.billing=billing;this.hr=hr;
    }
    @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP");}
    @GetMapping("/dashboard") public Map<String,Object> dashboard(org.springframework.security.core.Authentication auth){
        var report=billing.billingReport();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("totalClients",customers.listClients().size());
        result.put("totalReceived",report.stream().map(r->(BigDecimal)r.get("paid")).reduce(BigDecimal.ZERO,BigDecimal::add));
        result.put("outstanding",report.stream().map(r->(BigDecimal)r.get("balance")).reduce(BigDecimal.ZERO,BigDecimal::add));
        result.put("totalInvoices",billing.listInvoices().size());
        if(auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"))){
        result.put("activeEmployees",hr.employees().stream().filter(e->"Active".equals(e.status)).count());
        result.put("presentToday",hr.attendance().stream().filter(a->LocalDate.now().equals(a.date)&&"Present".equals(a.status)).count());
        result.put("pendingLeaves",hr.leaves().stream().filter(l->"Pending".equals(l.status)).count());
        }
        return result;
    }
}
