package com.codeb.ims;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.codeb.ims.repository.ChainRepository;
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
class ChainManagementTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ChainRepository chains;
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
    String create(String resource,Map<String,?> data)throws Exception {
        var r=mvc.perform(body(post("/api/"+resource),data)).andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }
    Map<String,String> chain(String name,String gst,String group){return Map.of("companyName",name,"gstnNo",gst,"groupId",group);}

    @Test void chainWorkflow()throws Exception {
        mvc.perform(get("/api/chains")).andExpect(status().isUnauthorized());
        login();
        String a=create("groups",Map.of("name","Module 3 Group A"));
        String b=create("groups",Map.of("name","Module 3 Group B"));
        String inactive=create("groups",Map.of("name","Module 3 Inactive Group"));
        mvc.perform(auth(delete("/api/groups/"+inactive))).andExpect(status().isNoContent());
        mvc.perform(body(post("/api/chains"),chain("","27ABCDE1234F4Z5",a))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/chains"),chain("Invalid GST","abc",a))).andExpect(status().isBadRequest());
        mvc.perform(body(post("/api/chains"),chain("Inactive","27ABCDE1234F4Z5",inactive))).andExpect(status().isBadRequest());

        String first=create("chains",chain("Module 3 Company A","27ABCDE1234F4Z5",a));
        String second=create("chains",chain("Module 3 Company B","27ABCDE1234F5Z5",a));
        var stored=chains.findById(first).orElseThrow();
        assertNotNull(stored.chainId);assertNotNull(stored.createdAt);assertNotNull(stored.updatedAt);
        assertNotEquals(stored.chainId,chains.findById(second).orElseThrow().chainId);
        mvc.perform(get("/api/chains").param("groupId",a).session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(body(post("/api/chains"),chain("Duplicate","27abcde1234f4z5",b))).andExpect(status().isConflict());
        mvc.perform(body(put("/api/chains/"+first),chain("Renamed","27ABCDE1234F6Z5",b)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("Renamed"))
            .andExpect(jsonPath("$.groupId").value(b)).andExpect(jsonPath("$.chainId").value(stored.chainId));
        mvc.perform(auth(delete("/api/groups/"+a))).andExpect(status().isConflict());
        mvc.perform(auth(delete("/api/chains/"+first))).andExpect(status().isNoContent());
        assertFalse(chains.findById(first).orElseThrow().isActive);
        mvc.perform(body(post("/api/chains"),chain("Duplicate inactive","27ABCDE1234F6Z5",a))).andExpect(status().isConflict());
        mvc.perform(body(patch("/api/chains/"+first+"/active"),Map.of("active",true)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.isActive").value(true));

        create("brands",Map.of("name","Module 3 Brand","chainId",second));
        mvc.perform(auth(delete("/api/chains/"+second))).andExpect(status().isConflict());
        assertTrue(chains.findById(second).orElseThrow().isActive);
    }
}
