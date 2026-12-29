package com.codeb.ims;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.util.regex.Pattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ExtendWith(OutputCaptureExtension.class)
class AuthFlowTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper mapper;
    record Session(MockHttpSession session,String token){}
    Session session()throws Exception{
        var res=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        return new Session((MockHttpSession)res.getRequest().getSession(false),mapper.readTree(res.getResponse().getContentAsString()).get("token").asText());
    }
    org.springframework.test.web.servlet.ResultActions send(Session s,String path,String json)throws Exception{
        return mvc.perform(post("/api/auth/"+path).session(s.session).header("X-CSRF-TOKEN",s.token).contentType(MediaType.APPLICATION_JSON).content(json));
    }
    String link(CapturedOutput output,String type){
        var m=Pattern.compile("#"+type+"\\?token=([A-Za-z0-9_-]+)").matcher(output.getAll());
        String token=null;while(m.find())token=m.group(1);
        if(token==null)throw new AssertionError("Missing email link");return token;
    }
    @Test void registerVerifyLoginResetLogout(CapturedOutput out)throws Exception{
        mvc.perform(get("/api/clients")).andExpect(status().isUnauthorized());
        Session s=session();
        send(s,"register","{\"name\":\"Fake Admin\",\"email\":\"no@example.com\",\"password\":\"ExamplePassword123!\",\"role\":\"ADMIN\"}").andExpect(status().isForbidden());
        send(s,"register","{\"name\":\"Sales Demo\",\"email\":\"sales@example.com\",\"password\":\"ExamplePassword123!\",\"role\":\"SALES\"}").andExpect(status().isCreated());
        String login="{\"email\":\"sales@example.com\",\"password\":\"ExamplePassword123!\"}";
        send(s,"login",login).andExpect(status().isUnauthorized());
        String verify=link(out,"verify");
        send(s,"verify","{\"token\":\""+verify+"\"}").andExpect(status().isOk());
        send(s,"verify","{\"token\":\""+verify+"\"}").andExpect(status().isBadRequest());
        send(s,"login",login).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("SALES"));
        mvc.perform(get("/api/clients").session(s.session)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/users").session(s.session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/payroll").session(s.session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard").session(s.session)).andExpect(status().isOk()).andExpect(jsonPath("$.activeEmployees").doesNotExist());
        Session reset=session();
        send(reset,"forgot","{\"email\":\"sales@example.com\"}").andExpect(status().isOk());
        String token=link(out,"reset");
        String body="{\"token\":\""+token+"\",\"password\":\"ChangedPassword123!\"}";
        send(reset,"reset",body).andExpect(status().isOk());
        send(reset,"reset",body).andExpect(status().isBadRequest());
        mvc.perform(get("/api/clients").session(s.session)).andExpect(status().isUnauthorized());
        send(reset,"login",login).andExpect(status().isUnauthorized());
        send(reset,"login","{\"email\":\"sales@example.com\",\"password\":\"ChangedPassword123!\"}").andExpect(status().isOk());
        // Re-read CSRF after authentication and perform secure logout.
        var r=mvc.perform(get("/api/auth/csrf").session(reset.session)).andReturn();
        String csrf=mapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/auth/logout").session(reset.session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        mvc.perform(get("/api/clients")).andExpect(status().isUnauthorized());
    }
}
