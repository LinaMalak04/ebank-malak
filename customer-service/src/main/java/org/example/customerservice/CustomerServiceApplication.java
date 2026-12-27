package org.example.customerservice;

import org.example.customerservice.entities.Customer;
import org.example.customerservice.repositories.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner start(CustomerRepository customerRepository) {
        return args -> customerRepository.saveAll(List.of(
                Customer.builder().firstName("Client").lastName("Un").email("client1@ebank.test").username("client1").build(),
                Customer.builder().firstName("Client").lastName("Deux").email("client2@ebank.test").username("client2").build(),
                Customer.builder().firstName("Client").lastName("Trois").email("client3@ebank.test").build()
        ));
    }
}
