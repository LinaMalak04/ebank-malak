package org.example.ebankservice.clients;

import org.example.ebankservice.model.Customer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Default answers returned when customer-service is unreachable or the circuit is open.
 */
@Component
public class CustomerRestClientFallback implements CustomerRestClient {

    @Override
    public Customer findCustomerById(Long id) {
        return Customer.builder()
                .id(id)
                .firstName("Not Available")
                .lastName("Not Available")
                .email("Not Available")
                .build();
    }

    /** Sans identité vérifiée, on refuse de répondre plutôt que de deviner le client. */
    @Override
    public Customer moi() {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service des clients indisponible");
    }

    @Override
    public List<Customer> allCustomers() {
        return List.of();
    }
}
