package org.example.ebankservice;

import org.example.ebankservice.clients.CustomerRestClient;
import org.example.ebankservice.model.Customer;
import org.example.ebankservice.repositories.BankAccountRepository;
import org.example.ebankservice.security.RolesKeycloak;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class AccountApiTest {
    @Autowired MockMvc mvc;
    @Autowired BankAccountRepository comptes;
    @MockitoBean CustomerRestClient clients;

    static RequestPostProcessor utilisateur(String nom, String role) {
        return jwt().jwt(j -> j.subject("id-" + nom).claim("preferred_username", nom)
                .claim("realm_access", Map.of("roles", List.of(role)))).authorities(new RolesKeycloak());
    }

    @Test
    void unClientNeVoitQueSesComptes() throws Exception {
        var client1 = utilisateur("client1", "CLIENT");
        when(clients.moi()).thenReturn(Customer.builder().id(1L).build());
        mvc.perform(get("/accounts/mes-comptes").with(client1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].customerId").value(1));
        String mien = comptes.findByCustomerId(1L).getFirst().getAccountId();
        String autre = comptes.findByCustomerId(2L).getFirst().getAccountId();
        mvc.perform(get("/accounts/" + mien + "/operations").with(client1)).andExpect(status().isOk());
        mvc.perform(get("/accounts/" + autre + "/operations").with(client1)).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/" + autre).with(client1)).andExpect(status().isForbidden());
        mvc.perform(get("/accounts").with(client1)).andExpect(status().isForbidden());
        mvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    void operationsReserveesAuConseiller() throws Exception {
        String compte = comptes.findByCustomerId(3L).getFirst().getAccountId();
        var debit = post("/accounts/" + compte + "/debit").contentType(MediaType.APPLICATION_JSON);
        mvc.perform(debit.content("{\"amount\":100,\"description\":\"test\"}").with(utilisateur("client1", "CLIENT")))
                .andExpect(status().isForbidden());
        var conseiller = utilisateur("conseiller1", "CONSEILLER");
        mvc.perform(post("/accounts/" + compte + "/debit").contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":100,\"description\":\"test\"}").with(conseiller)).andExpect(status().isOk());
        mvc.perform(post("/accounts/" + compte + "/debit").contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":9999999,\"description\":\"test\"}").with(conseiller)).andExpect(status().isBadRequest());
        mvc.perform(get("/accounts/" + compte + "/operations").with(conseiller))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void serviceClientsIndisponible() throws Exception {
        when(clients.moi()).thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        mvc.perform(get("/accounts/mes-comptes").with(utilisateur("client1", "CLIENT")))
                .andExpect(status().isServiceUnavailable());
    }
}
