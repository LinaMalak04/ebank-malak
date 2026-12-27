package org.example.customerservice;

import org.example.customerservice.security.RolesKeycloak;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class CustomerApiTest {
    @Autowired MockMvc mvc;

    static RequestPostProcessor utilisateur(String nom, String role) {
        return jwt().jwt(j -> j.subject("id-" + nom).claim("preferred_username", nom)
                .claim("realm_access", Map.of("roles", List.of(role)))).authorities(new RolesKeycloak());
    }

    @Test
    void unClientNeVoitQueSaFiche() throws Exception {
        mvc.perform(get("/customers/moi").with(utilisateur("client1", "CLIENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("client1@ebank.test"));
        mvc.perform(get("/customers").with(utilisateur("client1", "CLIENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/customers/2").with(utilisateur("client1", "CLIENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/customers/moi").with(utilisateur("inconnu", "CLIENT"))).andExpect(status().isNotFound());
        mvc.perform(get("/customers")).andExpect(status().isUnauthorized());
    }

    @Test
    void leConseillerConsulteTousLesClients() throws Exception {
        mvc.perform(get("/customers").with(utilisateur("conseiller1", "CONSEILLER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
    }
}
