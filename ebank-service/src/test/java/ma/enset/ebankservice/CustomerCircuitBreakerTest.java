package ma.enset.ebankservice;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import ma.enset.ebankservice.clients.CustomerRestClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/** Sans Eureka, customer-service est introuvable : chaque appel échoue et doit passer par le secours. */
@SpringBootTest(properties = "eureka.client.enabled=false")
class CustomerCircuitBreakerTest {
    @Autowired
    private CustomerRestClient customerRestClient;
    @Autowired
    private CircuitBreakerRegistry registry;

    @Test
    void usesTheFallbackThenOpensTheCircuit() {
        for (int i = 0; i < 5; i++) {
            assertThat(customerRestClient.getCustomerById(1L).getName()).isEqualTo("Non disponible");
        }
        assertThat(registry.circuitBreaker("customer-service").getState()).isEqualTo(CircuitBreaker.State.OPEN);
    }
}
