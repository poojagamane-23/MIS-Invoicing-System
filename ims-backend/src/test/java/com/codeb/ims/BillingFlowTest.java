package com.codeb.ims;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BillingFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    MockHttpSession session;
    String csrf;
    @BeforeEach void loginAdmin() throws Exception {
        var r=mvc.perform(MockMvcRequestBuilders.get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        session=(MockHttpSession)r.getRequest().getSession(false);
        csrf=mapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@example.com\",\"password\":\"TestAdminPassword123!\"}")).andExpect(status().isOk());
        var t=mvc.perform(MockMvcRequestBuilders.get("/api/auth/csrf").session(session)).andReturn();
        csrf=mapper.readTree(t.getResponse().getContentAsString()).get("token").asText();
    }
    private MockHttpServletRequestBuilder get(String url){return MockMvcRequestBuilders.get(url).session(session);}
    private MockHttpServletRequestBuilder post(String url){return MockMvcRequestBuilders.post(url).session(session).header("X-CSRF-TOKEN",csrf);}
    private MockHttpServletRequestBuilder put(String url){return MockMvcRequestBuilders.put(url).session(session).header("X-CSRF-TOKEN",csrf);}
    private MockHttpServletRequestBuilder patch(String url){return MockMvcRequestBuilders.patch(url).session(session).header("X-CSRF-TOKEN",csrf);}

    String create(String endpoint,String json) throws Exception {
        return mvc.perform(post("/api/"+endpoint).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }
    String idOf(String json)throws Exception{return mapper.readTree(json).get("id").asText();}

    @Test
    void fullBillingFlow()throws Exception {
        create("groups","{\"id\":\"GR-T\",\"name\":\"Test Group\"}");
        String chain=idOf(create("chains","{\"companyName\":\"Test Chain\",\"gstnNo\":\"27ABCDE1234F1Z5\",\"groupId\":\"GR-T\"}"));
        create("brands","{\"id\":\"BR-T\",\"name\":\"Test Brand\",\"chainId\":\""+chain+"\"}");
        create("subzones","{\"id\":\"SZ-T\",\"zoneName\":\"Test Subzone\",\"brandId\":\"BR-T\"}");
        String client=idOf(create("clients","""
            {"name":"Test Client","email":"test@example.com","phone":"1234567890","group":"GR-T","chain":"%s","brand":"BR-T","subzone":"SZ-T"}
            """.formatted(chain)));
        mvc.perform(get("/api/clients/"+client)).andExpect(status().isOk())
            .andExpect(jsonPath("$.chain").value(chain));
        String estimateBody="""
            {"clientId":"%s","date":"2026-01-01","description":"Support","quantity":2,"rate":100,"gst":18,"status":"Accepted","deliveryDate":"2026-01-10","deliveryDetails":"On site"}
            """.formatted(client);
        String temporary=idOf(create("estimates",estimateBody));
        mvc.perform(put("/api/estimates/"+temporary).contentType(MediaType.APPLICATION_JSON).content(estimateBody.replace("Support","Maintenance")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.service").value("Maintenance"));
        mvc.perform(MockMvcRequestBuilders.delete("/api/estimates/"+temporary).session(session).header("X-CSRF-TOKEN",csrf))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/estimates/"+temporary)).andExpect(status().isNotFound());
        mvc.perform(post("/api/estimates").contentType(MediaType.APPLICATION_JSON).content(estimateBody.replace("2026-01-10","2025-12-30")))
            .andExpect(status().isBadRequest());
        String estimate=idOf(create("estimates",estimateBody));
        mvc.perform(get("/api/estimates/"+estimate)).andExpect(status().isOk())
            .andExpect(jsonPath("$.chainId").value(chain)).andExpect(jsonPath("$.total").value(236.0))
            .andExpect(jsonPath("$.estimatedId").isNumber()).andExpect(jsonPath("$.totalCost").value(200.0))
            .andExpect(jsonPath("$.groupName").value("Test Group")).andExpect(jsonPath("$.brandName").value("Test Brand"))
            .andExpect(jsonPath("$.zoneName").value("Test Subzone")).andExpect(jsonPath("$.deliveryDate").value("2026-01-10"));
        mvc.perform(post("/api/estimates/"+estimate+"/invoice").contentType(MediaType.APPLICATION_JSON).content("{\"emailId\":\"billing@example.com\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(payment(estimate,237,"OVER")))
            .andExpect(status().isBadRequest());
        String first=idOf(create("payments",payment(estimate,100,"REF-A")));
        String partialInvoice=mapper.readTree(mvc.perform(get("/api/payments/"+first)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("invoiceId").asText();
        mvc.perform(get("/api/invoices/"+partialInvoice)).andExpect(status().isOk())
            .andExpect(jsonPath("$.invoiceNo").isNumber()).andExpect(jsonPath("$.status").value("Partial"))
            .andExpect(jsonPath("$.amountPaid").value(100.0)).andExpect(jsonPath("$.balance").value(136.0))
            .andExpect(jsonPath("$.chainGstn").value("27ABCDE1234F1Z5"));
        mvc.perform(get("/api/invoices/"+partialInvoice+"/pdf")).andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(get("/api/invoices")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(put("/api/estimates/"+estimate).contentType(MediaType.APPLICATION_JSON).content(estimateBody.replace("\"quantity\":2","\"quantity\":3")))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(payment(estimate,1,"REF-A")))
            .andExpect(status().isConflict());
        mvc.perform(MockMvcRequestBuilders.delete("/api/estimates/"+estimate).session(session).header("X-CSRF-TOKEN",csrf))
            .andExpect(status().isConflict());
        String finalPayment=create("payments",payment(estimate,136,"REF-B"));
        String invoice=mapper.readTree(finalPayment).get("invoiceId").asText();
        org.junit.jupiter.api.Assertions.assertEquals(partialInvoice,invoice);
        mvc.perform(get("/api/invoices/"+invoice)).andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(236.0)).andExpect(jsonPath("$.status").value("Paid"));
        mvc.perform(get("/api/payments/"+first)).andExpect(jsonPath("$.invoiceId").value(invoice));
        mvc.perform(get("/api/invoices")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch("/api/invoices/"+invoice+"/email").contentType(MediaType.APPLICATION_JSON).content("{\"emailId\":\"billing@example.com\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.emailId").value("billing@example.com"));
        mvc.perform(put("/api/estimates/"+estimate).contentType(MediaType.APPLICATION_JSON).content(estimateBody.replace("Support","Service support")))
            .andExpect(status().isOk());
        mvc.perform(get("/api/invoices/"+invoice)).andExpect(jsonPath("$.serviceDetails").value("Service support"));
        mvc.perform(post("/api/estimates/"+estimate+"/invoice").contentType(MediaType.APPLICATION_JSON).content("{\"emailId\":\"billing@example.com\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.email.status").value("PREVIEW")).andExpect(jsonPath("$.invoice.id").value(invoice));
        mvc.perform(MockMvcRequestBuilders.delete("/api/invoices/"+invoice).session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        mvc.perform(get("/api/invoices/"+invoice)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payments/"+first)).andExpect(status().isOk()).andExpect(jsonPath("$.invoiceId").isEmpty());
        mvc.perform(post("/api/estimates/"+estimate+"/invoice").contentType(MediaType.APPLICATION_JSON).content("{\"emailId\":\"billing@example.com\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.invoice.balance").value(0.0)).andExpect(jsonPath("$.invoice.amountPaid").value(236.0))
            .andExpect(jsonPath("$.email.status").value("PREVIEW"));
        mvc.perform(get("/api/reports/billing")).andExpect(status().isOk()).andExpect(jsonPath("$[0].paymentStatus").value("Paid"));
    }
    String payment(String estimate,int amount,String reference){
        return """
            {"estimateId":"%s","date":"2026-01-01","amount":%d,"method":"UPI","reference":"%s"}
            """.formatted(estimate,amount,reference);
    }
}
