package com.codeb.ims;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.codeb.ims.repository.BrandRepository;
import com.codeb.ims.repository.SubzoneRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class BrandManagementTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired BrandRepository brands;
    @Autowired SubzoneRepository subzones;
    MockHttpSession session;
    String csrf;

    void login() throws Exception {
        var r=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        session=(MockHttpSession)r.getRequest().getSession(false);
        csrf=mapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(body(post("/api/auth/login"),Map.of("email","admin@example.com","password","TestAdminPassword123!")))
          .andExpect(status().isOk());
        r=mvc.perform(get("/api/auth/csrf").session(session)).andExpect(status().isOk()).andReturn();
        csrf=mapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }
    MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder r){return r.session(session).header("X-CSRF-TOKEN",csrf);}
    MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder r,Map<String,?> data)throws Exception {
        return auth(r).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(data));
    }
    String create(String resource,Map<String,?> data)throws Exception{
        var r=mvc.perform(body(post("/api/"+resource),data)).andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }
    Map<String,String> brand(String name,String chain){return Map.of("brandName",name,"chainId",chain);}
    Map<String,String> chain(String name,String gst,String group){return Map.of("companyName",name,"gstnNo",gst,"groupId",group);}

    @Test void completeBrandWorkflow() throws Exception {
        mvc.perform(get("/api/brands")).andExpect(status().isUnauthorized());
        login();
        String a=create("groups",Map.of("name","Module 4 Group A"));
        String b=create("groups",Map.of("name","Module 4 Group B"));
        String ca=create("chains",chain("Company A","27ABCDE1234F7Z5",a));
        String cb=create("chains",chain("Company B","27ABCDE1234F8Z5",b));
        String inactive=create("chains",chain("Inactive company","27ABCDE1234F9Z5",a));
        mvc.perform(auth(delete("/api/chains/"+inactive))).andExpect(status().isNoContent());
        mvc.perform(body(post("/api/brands"),brand(" ",ca))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/brands"),brand("a".repeat(51),ca))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/brands"),Map.of("brandName","No company"))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/brands"),brand("Inactive company",inactive))).andExpect(status().isBadRequest());

        String first=create("brands",brand("Brand A",ca));
        String second=create("brands",brand("Brand B",ca));
        String third=create("brands",brand("Brand C",cb));
        var stored=brands.findById(first).orElseThrow();
        assertNotNull(stored.brandId);assertNotNull(stored.createdAt);assertNotNull(stored.updatedAt);
        assertNotEquals(stored.brandId,brands.findById(second).orElseThrow().brandId);
        assertTrue(stored.isActive);
        mvc.perform(get("/api/brands").param("chainId",ca).session(session))
          .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/brands").param("groupId",b).session(session))
          .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
          .andExpect(jsonPath("$[0].id").value(third));
        mvc.perform(get("/api/brands").param("chainId",ca).param("groupId",b).session(session))
          .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        mvc.perform(body(put("/api/brands/"+first),brand("Renamed brand",cb)))
          .andExpect(status().isOk()).andExpect(jsonPath("$.brandId").value(stored.brandId))
          .andExpect(jsonPath("$.brandName").value("Renamed brand"))
          .andExpect(jsonPath("$.chainId").value(cb)).andExpect(jsonPath("$.groupId").value(b));
        mvc.perform(auth(delete("/api/brands/"+first))).andExpect(status().isNoContent());
        assertFalse(brands.findById(first).orElseThrow().isActive);
        assertTrue(brands.existsById(first));
        mvc.perform(body(post("/api/subzones"),Map.of("name","Invalid Zone","brandId",first)))
          .andExpect(status().isBadRequest());
        mvc.perform(body(patch("/api/brands/"+first+"/active"),Map.of("active",true)))
          .andExpect(status().isOk()).andExpect(jsonPath("$.isActive").value(true));

        String zone=create("subzones",Map.of("name","Brand zone 1","brandId",second));
        create("subzones",Map.of("name","Brand zone 2","brandId",second));
        mvc.perform(get("/api/subzones/"+zone).session(session)).andExpect(status().isOk())
          .andExpect(jsonPath("$.brandId").value(second));
        mvc.perform(auth(delete("/api/brands/"+second))).andExpect(status().isConflict());
        assertTrue(brands.findById(second).orElseThrow().isActive);
        mvc.perform(auth(delete("/api/chains/"+ca))).andExpect(status().isConflict());

        String independentZone=create("subzones",Map.of("zoneName","Independent client zone","brandId",third));
        create("clients",Map.of("name","Brand test client","email","module4@example.com","phone","1234567890",
          "group",b,"chain",cb,"brand",third,"subzone",independentZone));
        mvc.perform(auth(delete("/api/brands/"+third))).andExpect(status().isConflict());
        mvc.perform(body(put("/api/brands/"+third),brand("Invalid move",ca))).andExpect(status().isConflict());
    }
}
