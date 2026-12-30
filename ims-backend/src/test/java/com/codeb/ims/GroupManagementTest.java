package com.codeb.ims;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.codeb.ims.entity.ClientGroup;
import com.codeb.ims.repository.ClientGroupRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class GroupManagementTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ClientGroupRepository groups;
    MockHttpSession session;
    String csrf;

    void loginAdmin() throws Exception {
        var res=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        session=(MockHttpSession)res.getRequest().getSession(false);
        csrf=mapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/auth/login").session(session)
            .header("X-CSRF-TOKEN",csrf).contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"admin@example.com\",\"password\":\"TestAdminPassword123!\"}"))
            .andExpect(status().isOk());
        res=mvc.perform(get("/api/auth/csrf").session(session)).andExpect(status().isOk()).andReturn();
        csrf=mapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    String create(String resource,String json) throws Exception {
        var res=mvc.perform(post("/api/"+resource).session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated()).andReturn();
        return mapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }

    @Test
    void createValidateRenameSoftDeleteRestoreAndProtectChain() throws Exception {
        mvc.perform(get("/api/groups")).andExpect(status().isUnauthorized());
        loginAdmin();
        mvc.perform(post("/api/groups").session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  \"}"))
            .andExpect(status().isBadRequest());
        String id=create("groups","{\"name\":\"Module 2 Independent Group\"}");
        assertTrue(groups.findById(id).orElseThrow().isActive);
        mvc.perform(post("/api/groups").session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  module 2 independent group  \"}"))
            .andExpect(status().isConflict());
        mvc.perform(put("/api/groups/"+id).session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Module 2 Renamed Group\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(delete("/api/groups/"+id).session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        ClientGroup stored=groups.findById(id).orElseThrow();
        assertFalse(stored.isActive);
        mvc.perform(get("/api/groups/"+id).session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.isActive").value(false));
        mvc.perform(post("/api/groups").session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Module 2 Renamed Group\"}"))
            .andExpect(status().isConflict());
        mvc.perform(patch("/api/groups/"+id+"/active").session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.isActive").value(true));

        String linked=create("groups","{\"name\":\"Module 2 Linked Group\"}");
        String chain=create("chains","{\"companyName\":\"Module 2 Chain\",\"gstnNo\":\"27ABCDE1234F2Z5\",\"groupId\":\""+linked+"\"}");
        mvc.perform(put("/api/groups/"+linked).session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Module 2 Linked Rename\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(linked));
        mvc.perform(get("/api/chains/"+chain).session(session)).andExpect(jsonPath("$.groupId").value(linked));
        mvc.perform(delete("/api/groups/"+linked).session(session).header("X-CSRF-TOKEN",csrf))
            .andExpect(status().isConflict());
        assertTrue(groups.findById(linked).orElseThrow().isActive);

        String clientGroup=create("groups","{\"name\":\"Module 2 Client Linked Group\"}");
        String clientChain=create("chains","{\"companyName\":\"Module 2 Client Chain\",\"gstnNo\":\"27ABCDE1234F3Z5\",\"groupId\":\""+clientGroup+"\"}");
        String brand=create("brands","{\"brandName\":\"Module 2 Brand\",\"chainId\":\""+clientChain+"\"}");
        String subzone=create("subzones","{\"zoneName\":\"Module 2 Subzone\",\"brandId\":\""+brand+"\"}");
        String clientBody="""
            {"name":"Module 2 Client","email":"module2@example.com","phone":"1234567890","group":"%s","chain":"%s","brand":"%s","subzone":"%s"}
            """.formatted(clientGroup,clientChain,brand,subzone);
        create("clients",clientBody);
        mvc.perform(delete("/api/groups/"+clientGroup).session(session).header("X-CSRF-TOKEN",csrf))
            .andExpect(status().isConflict());

        mvc.perform(delete("/api/groups/"+id).session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        mvc.perform(post("/api/clients").session(session).header("X-CSRF-TOKEN",csrf)
            .contentType(MediaType.APPLICATION_JSON).content(clientBody.replace(clientGroup,id)))
            .andExpect(status().isBadRequest());
    }
}
