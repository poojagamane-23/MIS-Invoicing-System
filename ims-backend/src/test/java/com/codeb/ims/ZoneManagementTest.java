package com.codeb.ims;

import com.fasterxml.jackson.databind.ObjectMapper;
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
class ZoneManagementTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired SubzoneRepository zones;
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
    MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder r,Map<String,?> data)throws Exception{
        return auth(r).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(data));
    }
    String create(String resource,Map<String,?> data)throws Exception{
        var r=mvc.perform(body(post("/api/"+resource),data)).andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }
    Map<String,String> zone(String name,String brand){return Map.of("zoneName",name,"brandId",brand);}
    Map<String,String> chain(String name,String gst,String group){return Map.of("companyName",name,"gstnNo",gst,"groupId",group);}
    Map<String,String> brand(String name,String chain){return Map.of("brandName",name,"chainId",chain);}

    @Test void zoneWorkflow()throws Exception{
        mvc.perform(get("/api/subzones")).andExpect(status().isUnauthorized());
        login();
        String ga=create("groups",Map.of("name","Module 5 Group A"));
        String gb=create("groups",Map.of("name","Module 5 Group B"));
        String ca=create("chains",chain("Zone Company A","29ABCDE1234F1Z5",ga));
        String cb=create("chains",chain("Zone Company B","29ABCDE1234F2Z5",gb));
        String ba=create("brands",brand("Zone Brand A",ca));
        String bb=create("brands",brand("Zone Brand B",cb));
        String bi=create("brands",brand("Zone Inactive Brand",ca));
        mvc.perform(auth(delete("/api/brands/"+bi))).andExpect(status().isNoContent());

        mvc.perform(body(post("/api/subzones"),zone(" ",ba))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/subzones"),zone("a".repeat(51),ba))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/subzones"),Map.of("zoneName","Missing brand"))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/subzones"),zone("Inactive brand",bi))).andExpect(status().isBadRequest());
        String first=create("subzones",zone("Marol",ba));
        String second=create("subzones",zone("Kurla",ba));
        String third=create("subzones",zone("Nashik",bb));
        var z=zones.findById(first).orElseThrow();
        assertNotNull(z.zoneId);assertNotNull(z.createdAt);assertNotNull(z.updatedAt);
        assertNotEquals(z.zoneId,zones.findById(second).orElseThrow().zoneId);
        assertTrue(z.isActive);

        mvc.perform(get("/api/subzones").param("brandId",ba).session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/subzones").param("chainId",cb).session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/subzones").param("groupId",ga).session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/subzones").param("brandId",ba).param("groupId",gb).session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(body(put("/api/subzones/"+first),zone("Andheri",bb)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.zoneId").value(z.zoneId))
            .andExpect(jsonPath("$.zoneName").value("Andheri")).andExpect(jsonPath("$.brandId").value(bb))
            .andExpect(jsonPath("$.groupId").value(gb)).andExpect(jsonPath("$.chainId").value(cb));

        mvc.perform(auth(delete("/api/subzones/"+first))).andExpect(status().isNoContent());
        assertTrue(zones.existsById(first));assertFalse(zones.findById(first).orElseThrow().isActive);
        mvc.perform(body(patch("/api/subzones/"+first+"/active"),Map.of("active",true)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.isActive").value(true));
        mvc.perform(auth(delete("/api/brands/"+ba))).andExpect(status().isConflict());
        mvc.perform(auth(delete("/api/subzones/"+second))).andExpect(status().isNoContent());
        // An inactive zone still retains the parent brand relationship.
        mvc.perform(auth(delete("/api/brands/"+ba))).andExpect(status().isConflict());

        Map<String,String> client=Map.of("name","Module 5 Client","email","zone@example.com","phone","1234567890",
            "group",gb,"chain",cb,"brand",bb,"subzone",third);
        String clientId=create("clients",client);
        mvc.perform(body(put("/api/subzones/"+third),zone("Invalid transfer",ba))).andExpect(status().isConflict());
        mvc.perform(auth(delete("/api/subzones/"+third))).andExpect(status().isNoContent());
        mvc.perform(get("/api/clients/"+clientId).session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.subzone").value(third));
        mvc.perform(body(post("/api/clients"),client)).andExpect(status().isBadRequest());
    }
}
