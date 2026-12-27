package org.example.ebankservice.clients;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Transmet à customer-service le jeton de l'utilisateur connecté. */
@Configuration
public class JetonFeign {
    @Bean
    RequestInterceptor jeton() {
        return requete -> {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth) {
                requete.header("Authorization", "Bearer " + auth.getToken().getTokenValue());
            }
        };
    }
}
