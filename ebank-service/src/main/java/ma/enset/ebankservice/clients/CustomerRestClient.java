package ma.enset.ebankservice.clients;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import ma.enset.ebankservice.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Client REST déclaratif : l'adresse de customer-service est trouvée grâce à Eureka. */
@FeignClient(name = "customer-service")
public interface CustomerRestClient {

    @GetMapping("/customers/{id}")
    @CircuitBreaker(name = "customer-service", fallbackMethod = "getDefaultCustomer")
    Customer getCustomerById(@PathVariable("id") Long id);

    /** Réponse de secours : le compte reste consultable même si customer-service est en panne. */
    default Customer getDefaultCustomer(Long id, Exception exception) {
        return Customer.builder().id(id).name("Non disponible").email("Non disponible").build();
    }
}
