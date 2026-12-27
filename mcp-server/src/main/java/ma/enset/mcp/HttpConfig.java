package ma.enset.mcp;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class HttpConfig {
    @Bean
    RestClient restClient(RestClient.Builder builder) {
        var fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(Duration.ofSeconds(3));
        fabrique.setReadTimeout(Duration.ofSeconds(10));
        return builder.requestFactory(fabrique).build();
    }
}
